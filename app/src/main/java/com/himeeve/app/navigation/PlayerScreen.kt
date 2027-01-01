package com.himeeve.app.navigation

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.FrameLayout
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlin.OptIn
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import com.himeeve.app.ui.components.AppText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import com.himeeve.app.network.HimeEveHttpClient
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.repository.SubtitleRepository
import com.himeeve.app.repository.SubtitleTrack
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.common.Tracks
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.CaptionStyleCompat
import androidx.navigation.NavController
import com.himeeve.app.R
import com.himeeve.app.models.Episode
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveMuted
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale
import com.himeeve.app.utils.SubtitleFileSupport
import com.himeeve.app.utils.EpisodeTrackingLaunch
import com.himeeve.app.utils.EpisodeTrackerManager
import com.himeeve.app.utils.WatchHistoryManager
import com.himeeve.app.data.FirestoreSyncRepository
import com.himeeve.app.viewModel.MovieViewModel

private val PlaybackSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
private const val SUBTITLE_PREFS = "himeeve_subtitle_preferences"
private const val DEFAULT_SUBTITLE_TEXT_COLOR = -1
private const val DEFAULT_SUBTITLE_BACKGROUND_COLOR = -1728053248
private const val DEFAULT_SUBTITLE_SIZE_SP = 24f
private const val EXTERNAL_SUBTITLE_TRACK_ID = "himeeve-external-subtitle"

private enum class SubtitleMode { AUTO, OFF, MANUAL }

private data class SubtitleTrackOption(
    val id: String,
    val trackGroup: TrackGroup,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val formatId: String?,
    val selected: Boolean
)

private data class SubtitleColorOption(val label: String, val color: Int)

private val subtitleTextColors = listOf(
    SubtitleColorOption("White", AndroidColor.WHITE),
    SubtitleColorOption("Yellow", AndroidColor.rgb(255, 230, 128)),
    SubtitleColorOption("Cyan", AndroidColor.rgb(130, 225, 255)),
    SubtitleColorOption("Mint", AndroidColor.rgb(147, 240, 190)),
    SubtitleColorOption("Pink", AndroidColor.rgb(255, 170, 205)),
    SubtitleColorOption("Black", AndroidColor.BLACK)
)

private val subtitleBackgroundColors = listOf(
    SubtitleColorOption("Clear", AndroidColor.TRANSPARENT),
    SubtitleColorOption("Light", 0x66000000),
    SubtitleColorOption("Medium", 0x99000000.toInt()),
    SubtitleColorOption("Strong", 0xDD000000.toInt()),
    SubtitleColorOption("Navy", 0xCC122033.toInt()),
    SubtitleColorOption("White", 0xCCFFFFFF.toInt())
)

private data class PlayerSeriesEpisode(
    val episode: Episode,
    val season: Season,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val tracking: EpisodeTrackingLaunch
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    navController: NavController,
    encodedTitle: String,
    encodedUrl: String,
    availableSourcesJson: String,
    isOfflinePlayback: Boolean = false,
    episodeTrackingJson: String = "",
    historyMetadataJson: String = "",
    movieViewModel: MovieViewModel? = null
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    var title by remember(encodedTitle) { mutableStateOf(encodedTitle.ifBlank { "HimeEve" }) }
    val fallbackUrl = encodedUrl.trim()

    val historyMeta = remember(historyMetadataJson) {
        if (historyMetadataJson.isBlank()) null
        else runCatching { org.json.JSONObject(historyMetadataJson) }.getOrNull()
    }

    val initialSources = remember(availableSourcesJson, fallbackUrl) {
        val parsed = runCatching {
            val array = JSONArray(availableSourcesJson)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val url = item.optString("url").trim()
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        add(
                            Source(
                                id = item.optInt("id", index),
                                quality = item.optString("quality", "Otomatis").ifBlank { "Otomatis" },
                                type = item.optString("type", "").orEmpty(),
                                url = url
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
        (parsed.ifEmpty {
            if (fallbackUrl.startsWith("http://") || fallbackUrl.startsWith("https://")) {
                listOf(Source(0, "Otomatis", "", fallbackUrl))
            } else emptyList()
        }).distinctBy { it.url }
    }

    var availableSources by remember(initialSources) { mutableStateOf(initialSources) }
    val preferredQuality = remember(context) {
        runCatching { AppSettingsManager.getPreferredQuality(context) }.getOrDefault("Auto")
    }
    var activeSource by remember(availableSources, preferredQuality) {
        val preferredMatch = if (!preferredQuality.equals("Auto", ignoreCase = true)) {
            availableSources.firstOrNull { it.quality.contains(preferredQuality, ignoreCase = true) }
        } else null
        mutableStateOf(
            preferredMatch
                ?: availableSources.firstOrNull { it.url == fallbackUrl }
                ?: availableSources.firstOrNull()
        )
    }
    var isPlaying by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var seekDraft by remember { mutableFloatStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }
    var duration by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var isFullScreen by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showEpisodeDrawer by remember { mutableStateOf(false) }
    val pipModeActive by com.himeeve.app.utils.PipHelper.isInPipMode.collectAsState()
    val isInPictureInPictureMode = pipModeActive || (activity?.isInPictureInPictureMode == true)
    var isSwitchingEpisode by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1f) }
    var isSpeedBoostActive by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudNonce by remember { mutableIntStateOf(0) }
    var meterHudType by remember { mutableIntStateOf(0) } // 0=none, 1=brightness, 2=volume
    var meterHudPercent by remember { mutableIntStateOf(0) }
    var meterHudVisible by remember { mutableStateOf(false) }
    var meterHudDragging by remember { mutableStateOf(false) }
    var meterHudHideNonce by remember { mutableIntStateOf(0) }
    var doubleTapSeekSide by remember { mutableIntStateOf(0) } // -1 = left, 1 = right
    var doubleTapSeekSec by remember { mutableIntStateOf(0) }
    var doubleTapSeekNonce by remember { mutableIntStateOf(0) }
    var autoFallbackNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(meterHudVisible, meterHudDragging, meterHudHideNonce) {
        if (meterHudVisible && !meterHudDragging) {
            kotlinx.coroutines.delay(800)
            meterHudVisible = false
        }
    }

    LaunchedEffect(doubleTapSeekNonce) {
        if (doubleTapSeekNonce > 0) {
            kotlinx.coroutines.delay(520)
            doubleTapSeekSide = 0
            doubleTapSeekSec = 0
        }
    }

    var episodeTracking by remember(episodeTrackingJson) {
        mutableStateOf(EpisodeTrackingLaunch.fromJson(episodeTrackingJson))
    }
    val autoNextEnabled = remember(context) {
        runCatching { AppSettingsManager.isAutoNextEnabled(context) }.getOrDefault(true)
    }
    var autoNextCountdownSec by remember { mutableStateOf<Int?>(null) }
    val seriesEpisodes = remember(movieViewModel?.state?.seasons, episodeTracking?.seriesId) {
        val tracking = episodeTracking ?: return@remember emptyList()
        movieViewModel?.state?.seasons.orEmpty().flatMapIndexed { sIdx, season ->
            season.episodes.mapIndexed { eIdx, episode ->
                PlayerSeriesEpisode(
                    episode = episode,
                    season = season,
                    seasonNumber = sIdx + 1,
                    episodeNumber = eIdx + 1,
                    tracking = EpisodeTrackerManager.trackingFor(
                        seriesId = tracking.seriesId,
                        seriesTitle = tracking.seriesTitle,
                        seriesPoster = tracking.seriesPoster,
                        season = season,
                        seasonNumber = sIdx + 1,
                        episode = episode,
                        episodeNumber = eIdx + 1
                    )
                )
            }
        }
    }
    val currentEpisodeIdx = remember(seriesEpisodes, episodeTracking?.episodeId) {
        val id = episodeTracking?.episodeId ?: return@remember -1
        seriesEpisodes.indexOfFirst { it.episode.id == id }
    }
    val nextEpisodeItem = remember(seriesEpisodes, currentEpisodeIdx) {
        if (currentEpisodeIdx >= 0) seriesEpisodes.getOrNull(currentEpisodeIdx + 1) else null
    }

    var episodeProgressLoaded by remember(episodeTracking?.progressKey, historyMetadataJson) {
        mutableStateOf(episodeTracking == null && historyMeta == null)
    }
    var resumePosition by remember(episodeTracking?.progressKey, historyMetadataJson) {
        mutableLongStateOf(0L)
    }
    LaunchedEffect(episodeTracking?.progressKey, historyMetadataJson) {
        val tracking = episodeTracking
        val hMeta = historyMeta
        if (tracking == null && hMeta == null) {
            episodeProgressLoaded = true
            return@LaunchedEffect
        }
        episodeProgressLoaded = false
        val loadedPos = withContext(Dispatchers.IO) {
            if (tracking != null) {
                val saved = EpisodeTrackerManager.getProgress(context.applicationContext, tracking.progressKey)
                val epPos = saved?.takeUnless { it.watched }?.positionMs ?: 0L
                if (epPos > 0L) epPos
                else WatchHistoryManager.getResumePositionMs(
                    context.applicationContext, tracking.seriesId, "serie", tracking.seasonNumber, tracking.episodeNumber
                )
            } else if (hMeta != null) {
                WatchHistoryManager.getResumePositionMs(
                    context.applicationContext,
                    hMeta.optInt("id", 0),
                    hMeta.optString("type", "movie")
                )
            } else 0L
        }
        resumePosition = loadedPos
        episodeProgressLoaded = true
    }

    var subtitleMode by remember { mutableStateOf(SubtitleMode.AUTO) }
    var subtitleTrackOptions by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }
    var selectedSubtitleTrackId by remember { mutableStateOf<String?>(null) }
    var rawImportedSubtitle by remember { mutableStateOf<SubtitleFileSupport.ImportedSubtitle?>(null) }
    var importedSubtitle by remember { mutableStateOf<SubtitleFileSupport.ImportedSubtitle?>(null) }
    var subtitleOffsetMs by remember { mutableLongStateOf(0L) }
    var subtitleImportError by remember { mutableStateOf<String?>(null) }
    var isImportingSubtitle by remember { mutableStateOf(false) }
    var retryWithoutSubtitle by remember { mutableStateOf(false) }
    var remoteSubtitles by remember(title, episodeTracking?.progressKey) { mutableStateOf<List<SubtitleTrack>>(emptyList()) }
    var isLoadingRemoteSubtitles by remember(title, episodeTracking?.progressKey) { mutableStateOf(false) }
    var applyingRemoteSubtitleId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(title, episodeTracking?.progressKey, isOfflinePlayback) {
        if (isOfflinePlayback || title.isBlank() || title.equals("HimeEve", ignoreCase = true)) {
            return@LaunchedEffect
        }
        val currentUrl = activeSource?.url.orEmpty()
        if (currentUrl.contains(".m3u8") && title.contains("live", ignoreCase = true)) {
            return@LaunchedEffect
        }
        isLoadingRemoteSubtitles = true
        val fetched = runCatching {
            val type = if (episodeTracking != null) "series" else "movie"
            val s = episodeTracking?.seasonNumber ?: 1
            val e = episodeTracking?.episodeNumber ?: 1
            SubtitleRepository.findSubtitlesByTitle(title, type = type, season = s, episode = e)
        }.getOrDefault(emptyList())
        remoteSubtitles = fetched.take(6)
        isLoadingRemoteSubtitles = false
    }

    val subtitlePrefs = remember(context) {
        context.getSharedPreferences(SUBTITLE_PREFS, android.content.Context.MODE_PRIVATE)
    }
    var subtitleTextColor by remember(subtitlePrefs) {
        mutableIntStateOf(subtitlePrefs.getInt("text_color", DEFAULT_SUBTITLE_TEXT_COLOR))
    }
    var subtitleBackgroundColor by remember(subtitlePrefs) {
        mutableIntStateOf(subtitlePrefs.getInt("background_color", DEFAULT_SUBTITLE_BACKGROUND_COLOR))
    }
    val dsSettings = remember(context) {
        runCatching { com.himeeve.app.utils.HimeEvePreferences.getSnapshotBlocking(context) }
            .getOrDefault(com.himeeve.app.utils.HimeEveSettingsSnapshot())
    }
    var subtitleSizeSp by remember(subtitlePrefs, dsSettings) {
        val fallbackSp = com.himeeve.app.utils.HimeEvePreferences.subtitleSizeSp(dsSettings.subtitleSize)
        val saved = if (subtitlePrefs.contains("size_sp")) subtitlePrefs.getFloat("size_sp", fallbackSp) else fallbackSp
        mutableFloatStateOf(saved.coerceIn(14f, 36f))
    }
    var subtitleFontName by remember(subtitlePrefs) {
        mutableStateOf(subtitlePrefs.getString("font_name", null))
    }
    var subtitleTypeface by remember { mutableStateOf<Typeface?>(null) }
    var fontImportError by remember { mutableStateOf<String?>(null) }
    var isImportingFont by remember { mutableStateOf(false) }

    // Player.Listener lives for the lifetime of ExoPlayer. Keep volatile Compose values fresh
    // without removing/releasing the player whenever subtitle or episode UI state changes.
    var failedSourceUrls by remember(availableSources) { mutableStateOf<Set<String>>(emptySet()) }
    val latestImportedSubtitle by rememberUpdatedState(importedSubtitle)
    val latestRetryWithoutSubtitle by rememberUpdatedState(retryWithoutSubtitle)
    val latestAvailableSources by rememberUpdatedState(availableSources)
    val latestActiveSource by rememberUpdatedState(activeSource)
    val latestFailedSourceUrls by rememberUpdatedState(failedSourceUrls)
    val latestEpisodeTracking by rememberUpdatedState(episodeTracking)
    val latestNextEpisode by rememberUpdatedState(nextEpisodeItem)

    val coroutineScope = rememberCoroutineScope()

    val activeUrl = activeSource?.url.orEmpty()
    val vidPrimeCookie = if (activeUrl.contains("vcookie=", ignoreCase = true)) {
        extractVidPrimeCookie(activeUrl)
    } else ""
    val vidPrimeHost = when {
        activeUrl.contains("hakunaymatata.com", ignoreCase = true) -> "hakunaymatata.com"
        // Signed HLS playlists (hscow CDN) also need the VidPrime referer/origin.
        activeUrl.contains("hscow.com", ignoreCase = true) -> "hscow.com"
        else -> ""
    }
    val exoPlayer = remember(context, isOfflinePlayback, vidPrimeHost, vidPrimeCookie) {
        val loadControl = HimeEveDownloadManager.createFastLoadControl()
        // VidPrime CDN streams (*.hakunaymatata.com) require the Edge-Cache-Cookie header
        // embedded in the source URL; other providers keep the default data source.
        val dataSourceFactory = if (vidPrimeHost.isNotEmpty() || vidPrimeCookie.isNotEmpty()) {
            HimeEveDownloadManager.playbackDataSourceFactoryWithHeaders(
                context = context,
                forceOffline = isOfflinePlayback,
                cookieHeader = vidPrimeCookie,
                hostPrefix = vidPrimeHost,
                referer = if (vidPrimeHost.isNotEmpty()) "https://vidprime.top/" else ""
            )
        } else {
            HimeEveDownloadManager.playbackDataSourceFactory(context, isOfflinePlayback)
        }
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(dataSourceFactory)
            )
            .setLoadControl(loadControl)
            .build()
            .apply {
                setSeekParameters(SeekParameters.CLOSEST_SYNC)
                setHandleAudioBecomingNoisy(true)
                setPlaybackParameters(PlaybackParameters(1f))
            }
    }

    LaunchedEffect(Unit) {
        // A previous process may have been killed before it could clean up its temporary
        // side-loaded files. No previous PlayerScreen is active at this point.
        withContext(Dispatchers.IO) { SubtitleFileSupport.cleanupStoredSubtitles(context) }
        val storedFont = withContext(Dispatchers.IO) { SubtitleFileSupport.findStoredFont(context) }
        if (storedFont != null) {
            val loadedTypeface = withContext(Dispatchers.IO) {
                runCatching { Typeface.createFromFile(storedFont) }.getOrNull()
            }
            if (loadedTypeface != null) {
                subtitleTypeface = loadedTypeface
            } else {
                SubtitleFileSupport.removeStoredFont(context)
                subtitleFontName = null
            }
        } else {
            subtitleFontName = null
        }
    }

    LaunchedEffect(subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp, subtitleFontName) {
        subtitlePrefs.edit()
            .putInt("text_color", subtitleTextColor)
            .putInt("background_color", subtitleBackgroundColor)
            .putFloat("size_sp", subtitleSizeSp.coerceIn(16f, 36f))
            .apply {
                if (subtitleFontName.isNullOrBlank()) remove("font_name")
                else putString("font_name", subtitleFontName)
            }
            .apply()
    }

    fun showHud(message: String) {
        gestureHudText = message
        gestureHudNonce++
    }

    LaunchedEffect(gestureHudNonce) {
        if (gestureHudNonce > 0) {
            delay(1_150)
            gestureHudText = null
        }
    }

    LaunchedEffect(autoFallbackNotice) {
        if (autoFallbackNotice != null) {
            delay(2_800)
            autoFallbackNotice = null
        }
    }

    fun applySubtitleSyncOffset(newOffsetMs: Long) {
        val raw = rawImportedSubtitle ?: return
        subtitleOffsetMs = newOffsetMs
        coroutineScope.launch {
            val shiftedFile = withContext(Dispatchers.IO) {
                runCatching {
                    SubtitleFileSupport.createShiftedSubtitleFile(context, raw.file, raw.mimeType, newOffsetMs)
                }.getOrDefault(raw.file)
            }
            importedSubtitle = raw.copy(file = shiftedFile)
            retryWithoutSubtitle = false
            subtitleMode = SubtitleMode.AUTO
            selectedSubtitleTrackId = null
            resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            retryNonce++
            val label = if (newOffsetMs == 0L) "Reset 0 dtk" else String.format(Locale.US, "%+.1f dtk", newOffsetMs / 1000f)
            showHud("Sinkronisasi Subtitle: $label")
        }
    }

    fun playSeriesEpisode(target: PlayerSeriesEpisode) {
        if (isSwitchingEpisode) return
        autoNextCountdownSec = null
        coroutineScope.launch {
            isSwitchingEpisode = true
            isLoading = true
            playbackError = null
            val resolvedSources = if (target.episode.sources.any { it.url.startsWith("http", true) }) {
                target.episode.sources.filter { it.url.startsWith("http", true) }
            } else if (ProviderManager.ownsId(target.episode.id)) {
                withContext(Dispatchers.IO) {
                    runCatching { ProviderManager.resolveSources(target.episode.id) }.getOrDefault(emptyList())
                }.filter { it.url.startsWith("http", true) }.also { found ->
                    if (found.isNotEmpty()) {
                        movieViewModel?.updateEpisodeSources(target.episode.id, found)
                    }
                }
            } else emptyList()

            if (resolvedSources.isNotEmpty()) {
                val baseSeriesTitle = target.tracking.seriesTitle.ifBlank { title.substringBefore(" · ").trim() }
                title = "$baseSeriesTitle · ${target.episode.title}"
                episodeTracking = target.tracking
                availableSources = resolvedSources.distinctBy { it.url }
                failedSourceUrls = emptySet()
                val prefMatch = if (!preferredQuality.equals("Auto", ignoreCase = true)) {
                    availableSources.firstOrNull { it.quality.contains(preferredQuality, ignoreCase = true) }
                } else null
                activeSource = prefMatch ?: availableSources.firstOrNull()
                rawImportedSubtitle = null
                importedSubtitle = null
                subtitleOffsetMs = 0L
                retryWithoutSubtitle = false
                subtitleImportError = null
                resumePosition = 0L
                showEpisodeDrawer = false
                retryNonce++
                showHud("Memutar Ep. ${target.episodeNumber}")
            } else {
                isLoading = false
                showHud("Sumber episode ini belum tersedia")
            }
            isSwitchingEpisode = false
        }
    }

    LaunchedEffect(autoNextCountdownSec) {
        val sec = autoNextCountdownSec ?: return@LaunchedEffect
        if (sec <= 0) {
            val target = nextEpisodeItem
            autoNextCountdownSec = null
            if (target != null) playSeriesEpisode(target)
        } else {
            delay(1_000)
            if (autoNextCountdownSec == sec) {
                autoNextCountdownSec = sec - 1
            }
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isImportingSubtitle = true
                subtitleImportError = null
                val result = runCatching {
                    withContext(Dispatchers.IO) { SubtitleFileSupport.importSubtitle(context, uri) }
                }
                result.onSuccess { imported ->
                    subtitleOffsetMs = 0L
                    rawImportedSubtitle = imported
                    importedSubtitle = imported
                    retryWithoutSubtitle = false
                    subtitleMode = SubtitleMode.AUTO
                    selectedSubtitleTrackId = null
                    resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                    retryNonce++
                    showControls = true
                }.onFailure { error ->
                    subtitleImportError = error.message ?: "Gagal mengimpor file subtitle."
                }
                isImportingSubtitle = false
            }
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isImportingFont = true
                fontImportError = null
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val imported = SubtitleFileSupport.importFont(context, uri)
                        imported to Typeface.createFromFile(imported.file)
                    }
                }
                result.onSuccess { (imported, typeface) ->
                    subtitleFontName = imported.displayName
                    subtitleTypeface = typeface
                }.onFailure { error ->
                    fontImportError = error.message ?: "Gagal mengimpor font ini."
                }
                isImportingFont = false
            }
        }
    }

    // Loading overlay now uses lightweight HimeEve fox mascot + CircularProgressIndicator.

    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val previousOrientation = activity?.requestedOrientation
        val previousSystemBarsBehavior = controller?.systemBarsBehavior
        val previousCutoutMode = window?.attributes?.layoutInDisplayCutoutMode

        // Automatically lock/switch playback screen into landscape fullscreen ("Tonton Sekarang").
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window?.let { currentWindow ->
            currentWindow.attributes = currentWindow.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window?.let { WindowCompat.setDecorFitsSystemWindows(it, false) }
        controller?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null && previousCutoutMode != null) {
                window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = previousCutoutMode }
            }
            controller?.apply {
                show(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = previousSystemBarsBehavior ?: WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
            if (activity != null) {
                activity.requestedOrientation = when (previousOrientation) {
                    null,
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    else -> previousOrientation
                }
            }
        }
    }

    BackHandler(enabled = showSettings || showEpisodeDrawer || isLocked) {
        when {
            showSettings -> showSettings = false
            showEpisodeDrawer -> showEpisodeDrawer = false
            isLocked -> {
                isLocked = false
                showControls = true
                showHud("Kunci layar dibuka")
            }
        }
    }

    suspend fun persistHistorySnapshot(pos: Long, dur: Long, completed: Boolean, capturedAt: Long) {
        val hMeta = historyMeta
        val tracking = episodeTracking
        val entry = when {
            hMeta != null -> WatchHistoryManager.recordPlayback(
                context = context.applicationContext,
                id = hMeta.optInt("id", 0),
                type = hMeta.optString("type", "movie"),
                title = hMeta.optString("title", title),
                posterUrl = hMeta.optString("poster", ""),
                coverUrl = hMeta.optString("cover", ""),
                category = hMeta.optString("category", "film"),
                seasonNumber = tracking?.seasonNumber ?: hMeta.optInt("seasonNumber", 0),
                episodeNumber = tracking?.episodeNumber ?: hMeta.optInt("episodeNumber", 0),
                episodeTitle = tracking?.episodeTitle.orEmpty(),
                positionMs = if (completed && dur > 0L) dur else pos,
                durationMs = dur,
                capturedAtMs = capturedAt
            )
            tracking != null -> WatchHistoryManager.recordPlayback(
                context = context.applicationContext,
                id = tracking.seriesId,
                type = "serie",
                title = tracking.seriesTitle,
                posterUrl = tracking.seriesPoster,
                coverUrl = tracking.seriesPoster,
                category = "anime",
                seasonNumber = tracking.seasonNumber,
                episodeNumber = tracking.episodeNumber,
                episodeTitle = tracking.episodeTitle,
                positionMs = if (completed && dur > 0L) dur else pos,
                durationMs = dur,
                capturedAtMs = capturedAt
            )
            else -> null
        }
        if (entry != null) {
            runCatching {
                FirestoreSyncRepository.syncWatchHistoryEntry(context.applicationContext, entry)
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    val checkpointPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val checkpointDuration = exoPlayer.duration.coerceAtLeast(0L)
                    val capturedAt = System.currentTimeMillis()
                    coroutineScope.launch(Dispatchers.IO) {
                        latestEpisodeTracking?.let { tracking ->
                            EpisodeTrackerManager.recordPlayback(
                                context.applicationContext, tracking, checkpointPosition, checkpointDuration,
                                capturedAtMs = capturedAt
                            )
                        }
                        persistHistorySnapshot(checkpointPosition, checkpointDuration, completed = false, capturedAt = capturedAt)
                        withContext(Dispatchers.Main) {
                            movieViewModel?.loadWatchHistory(context)
                        }
                    }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // A malformed/unsupported side-loaded subtitle must never permanently prevent
                // the movie itself from playing. Retry once without the optional subtitle.
                if (latestImportedSubtitle != null && !latestRetryWithoutSubtitle) {
                    resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                    retryWithoutSubtitle = true
                    subtitleImportError = "Pemutaran gagal saat subtitle eksternal terpasang. Mencoba ulang tanpa subtitle."
                    isLoading = true
                    isPlaying = false
                    retryNonce++
                    return
                }
                // Automatic multi-source fallback: if another mirror/quality exists, try it seamlessly.
                val currentUrl = latestActiveSource?.url
                val updatedFailed = if (!currentUrl.isNullOrBlank()) latestFailedSourceUrls + currentUrl else latestFailedSourceUrls
                val nextSource = latestAvailableSources.firstOrNull { it.url !in updatedFailed }
                if (nextSource != null) {
                    resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                    failedSourceUrls = updatedFailed
                    activeSource = nextSource
                    autoFallbackNotice = "Server utama bermasalah · Beralih otomatis ke ${nextSource.quality.ifBlank { "mirror lain" }}"
                    playbackError = null
                    isLoading = true
                    isPlaying = false
                    retryNonce++
                    return
                }
                failedSourceUrls = updatedFailed
                val deadId = historyMeta?.optInt("id", 0)?.takeIf { it > 0 }
                    ?: latestEpisodeTracking?.seriesId?.takeIf { it > 0 }
                if (deadId != null) {
                    com.himeeve.app.providers.ProviderManager.markUnavailable(deadId)
                }
                playbackError = buildString {
                    append("Gagal memutar video: ")
                    append(error.errorCodeName)
                    error.message?.takeIf(String::isNotBlank)?.let { append("\n"); append(it.take(180)) }
                }
                isLoading = false
                isPlaying = false
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isLoading = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
                if (playbackState == Player.STATE_READY) {
                    duration = exoPlayer.duration.coerceAtLeast(0L)
                    playbackError = null
                }
                if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                    val checkpointPosition = exoPlayer.duration.coerceAtLeast(exoPlayer.currentPosition).coerceAtLeast(0L)
                    val checkpointDuration = exoPlayer.duration.coerceAtLeast(0L)
                    val capturedAt = System.currentTimeMillis()
                    val activeTracking = latestEpisodeTracking
                    coroutineScope.launch(Dispatchers.IO) {
                        activeTracking?.let { tracking ->
                            EpisodeTrackerManager.recordPlayback(
                                context.applicationContext, tracking, checkpointPosition, checkpointDuration,
                                completed = true, capturedAtMs = capturedAt
                            )
                        }
                        persistHistorySnapshot(checkpointPosition, checkpointDuration, completed = true, capturedAt = capturedAt)
                        withContext(Dispatchers.Main) {
                            activeTracking?.let { movieViewModel?.refreshEpisodeProgress(context, it.seriesId) }
                            movieViewModel?.loadWatchHistory(context)
                            if (autoNextEnabled && latestNextEpisode != null && autoNextCountdownSec == null) {
                                autoNextCountdownSec = 5
                            }
                        }
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val options = buildList {
                    tracks.groups.forEachIndexed { groupIndex, group ->
                        if (group.type == C.TRACK_TYPE_TEXT) {
                            for (trackIndex in 0 until group.length) {
                                if (!group.isTrackSupported(trackIndex)) continue
                                val format = group.getTrackFormat(trackIndex)
                                val language = format.language
                                    ?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }
                                val rawLabel = format.label?.trim()?.takeIf { it.isNotEmpty() }
                                val label = listOfNotNull(rawLabel, language?.uppercase(Locale.ROOT))
                                    .distinct()
                                    .joinToString(" · ")
                                    .ifBlank { "Subtitle ${size + 1}" }
                                add(
                                    SubtitleTrackOption(
                                        id = "$groupIndex:$trackIndex:${format.id.orEmpty()}",
                                        trackGroup = group.mediaTrackGroup,
                                        trackIndex = trackIndex,
                                        label = label,
                                        language = language,
                                        formatId = format.id,
                                        selected = group.isTrackSelected(trackIndex)
                                    )
                                )
                            }
                        }
                    }
                }
                subtitleTrackOptions = options
                selectedSubtitleTrackId = options.firstOrNull { it.selected }?.id

            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val finalPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            val finalDuration = exoPlayer.duration.coerceAtLeast(0L)
            val completed = exoPlayer.playbackState == Player.STATE_ENDED
            val capturedAt = System.currentTimeMillis()
            val tracking = episodeTracking
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                if (tracking != null) {
                    EpisodeTrackerManager.recordPlayback(
                        context.applicationContext, tracking,
                        finalPosition, finalDuration,
                        completed = completed,
                        capturedAtMs = capturedAt
                    )
                }
                persistHistorySnapshot(finalPosition, finalDuration, completed = completed, capturedAt = capturedAt)
                runCatching { SubtitleFileSupport.cleanupStoredSubtitles(context.applicationContext) }
                withContext(Dispatchers.Main.immediate) {
                    if (tracking != null) movieViewModel?.refreshEpisodeProgress(context, tracking.seriesId)
                    movieViewModel?.loadWatchHistory(context)
                }
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Keep automatic side-load selection in Compose state rather than inside the long-lived
    // Player.Listener. That prevents a fast manual track tap from racing a stale AUTO callback.
    LaunchedEffect(subtitleTrackOptions, importedSubtitle, subtitleMode) {
        // `importedSubtitle` is backed by Compose's delegated state, so capture a stable local
        // value before reading its properties; Kotlin cannot smart-promote a delegated property.
        val activeImportedSubtitle = importedSubtitle ?: return@LaunchedEffect
        if (subtitleMode != SubtitleMode.AUTO) return@LaunchedEffect
        val externalOption = subtitleTrackOptions.firstOrNull { it.formatId == EXTERNAL_SUBTITLE_TRACK_ID }
            ?: subtitleTrackOptions.firstOrNull {
                it.label.contains(activeImportedSubtitle.displayName, ignoreCase = true)
            }
        if (externalOption != null && !externalOption.selected) {
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .addOverride(TrackSelectionOverride(externalOption.trackGroup, listOf(externalOption.trackIndex)))
                .build()
        }
    }

    LaunchedEffect(activeSource?.url, retryNonce, importedSubtitle, retryWithoutSubtitle, episodeProgressLoaded) {
        if (!episodeProgressLoaded) {
            isLoading = true
            return@LaunchedEffect
        }
        val sourceUrl = activeSource?.url.orEmpty()
        playbackError = null
        duration = 0L
        if (sourceUrl.isBlank()) {
            isLoading = false
            playbackError = "URL video tidak tersedia dalam katalog."
            return@LaunchedEffect
        }

        // VidPrime DASH URLs carry the CDN cookie as `vcookie=` — strip it from the
        // media URI (the data source already sends it as the Cookie header).
        val mediaUri = runCatching {
            // `vcookie` only exists so the data source can rebuild the Cookie header; the
            // player itself must never send it to the CDN.
            val base = sourceUrl.substringBefore("vcookie=").trimEnd('?', '&')
            android.net.Uri.parse(base)
        }.getOrNull()
        if (mediaUri == null || mediaUri.scheme?.lowercase() !in setOf("http", "https")) {
            isLoading = false
            playbackError = "Tautan stream tidak didukung. Gunakan tautan media HTTP/HTTPS."
            return@LaunchedEffect
        }

        try {
            isLoading = true
            isPlaying = false
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            subtitleTrackOptions = emptyList()
            selectedSubtitleTrackId = null
            if (subtitleMode == SubtitleMode.MANUAL) {
                // An override belongs to a particular TrackGroup and must not leak to a new source.
                subtitleMode = SubtitleMode.AUTO
                selectedSubtitleTrackId = null
            }
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, subtitleMode == SubtitleMode.OFF)
                .build()

            val subtitleConfigurations = importedSubtitle
                ?.takeUnless { retryWithoutSubtitle }
                ?.let { imported ->
                    listOf(
                        MediaItem.SubtitleConfiguration.Builder(android.net.Uri.fromFile(imported.file))
                            .setId(EXTERNAL_SUBTITLE_TRACK_ID)
                            .setMimeType(imported.mimeType)
                            .setLanguage("und")
                            .setLabel(imported.displayName)
                            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                            .build()
                    )
                }
                .orEmpty()

            val mediaItem = MediaItem.Builder()
                .setUri(mediaUri)
                .setSubtitleConfigurations(subtitleConfigurations)
                .apply {
                    HimeEveDownloadManager.inferMimeType(sourceUrl, activeSource?.type.orEmpty())?.let {
                        setMimeType(it)
                    }
                }
                .build()
            exoPlayer.setMediaItem(mediaItem, resumePosition)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            exoPlayer.setPlaybackParameters(PlaybackParameters(if (isSpeedBoostActive) 2f else playbackSpeed))
            exoPlayer.volume = if (isMuted) 0f else 1f
        } catch (error: Exception) {
            isLoading = false
            isPlaying = false
            playbackError = "Gagal menyiapkan stream: ${error.message ?: "Kesalahan tidak diketahui"}"
        }
    }

    LaunchedEffect(exoPlayer, episodeTracking, historyMetadataJson) {
        var lastEpisodeCheckpointAt = 0L
        var preResolvedNextEpId = -1
        while (true) {
            currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            duration = exoPlayer.duration.coerceAtLeast(0L)
            if (!isSeeking) seekDraft = currentPosition.toFloat()

            val nextEp = latestNextEpisode
            if (isPlaying &&
                nextEp != null &&
                duration > 0L &&
                currentPosition >= (duration * 4L) / 5L &&
                nextEp.episode.id != preResolvedNextEpId
            ) {
                preResolvedNextEpId = nextEp.episode.id
                val alreadyHasHttp = nextEp.episode.sources.any { it.url.startsWith("http", true) }
                if (!alreadyHasHttp && ProviderManager.ownsId(nextEp.episode.id)) {
                    coroutineScope.launch(Dispatchers.IO) {
                        val found = runCatching { ProviderManager.resolveSources(nextEp.episode.id) }
                            .getOrDefault(emptyList())
                            .filter { it.url.startsWith("http", true) }
                        if (found.isNotEmpty()) {
                            withContext(Dispatchers.Main) {
                                movieViewModel?.updateEpisodeSources(nextEp.episode.id, found)
                            }
                        }
                    }
                }
            }

            val tracking = episodeTracking
            val now = android.os.SystemClock.elapsedRealtime()
            if (isPlaying && duration > 0L && now - lastEpisodeCheckpointAt >= 5_000L) {
                val capturedAt = System.currentTimeMillis()
                val pos = currentPosition
                val dur = duration
                withContext(Dispatchers.IO) {
                    if (tracking != null) {
                        EpisodeTrackerManager.recordPlayback(
                            context.applicationContext, tracking, pos, dur, capturedAtMs = capturedAt
                        )
                    }
                    persistHistorySnapshot(pos, dur, completed = false, capturedAt = capturedAt)
                }
                lastEpisodeCheckpointAt = now
            }
            delay(700)
        }
    }

    LaunchedEffect(showControls, isPlaying, playbackError, showSettings, showEpisodeDrawer, isLocked) {
        if (showControls && isPlaying && playbackError == null && !showSettings && !showEpisodeDrawer) {
            delay(if (isLocked) 2_500 else 4_500)
            showControls = false
        }
    }

    var containerWidthPx by remember { mutableIntStateOf(1) }
    var containerHeightPx by remember { mutableIntStateOf(1) }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { size ->
                containerWidthPx = size.width.coerceAtLeast(1)
                containerHeightPx = size.height.coerceAtLeast(1)
            }
            .pointerInput(isLocked, playbackSpeed) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (isSpeedBoostActive && event.changes.none { it.pressed }) {
                            isSpeedBoostActive = false
                            exoPlayer.setPlaybackParameters(PlaybackParameters(playbackSpeed))
                        }
                    }
                }
            }
            .pointerInput(isLocked, containerWidthPx) {
                detectTapGestures(
                    onTap = { showControls = !showControls },
                    onDoubleTap = { offset ->
                        if (isLocked) {
                            showControls = true
                            return@detectTapGestures
                        }
                        val width = containerWidthPx.toFloat()
                        when {
                            offset.x < width * 0.35f -> {
                                val nextPos = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(nextPos)
                                currentPosition = nextPos
                                doubleTapSeekSec = if (doubleTapSeekSide == -1) doubleTapSeekSec + 10 else 10
                                doubleTapSeekSide = -1
                                doubleTapSeekNonce++
                            }
                            offset.x > width * 0.65f -> {
                                val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val nextPos = (exoPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                                exoPlayer.seekTo(nextPos)
                                currentPosition = nextPos
                                doubleTapSeekSec = if (doubleTapSeekSide == 1) doubleTapSeekSec + 10 else 10
                                doubleTapSeekSide = 1
                                doubleTapSeekNonce++
                            }
                            else -> {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                    showHud("Dijeda")
                                } else {
                                    exoPlayer.play()
                                    showHud("Diputar")
                                }
                            }
                        }
                    },
                    onLongPress = {
                        if (!isLocked && isPlaying) {
                            isSpeedBoostActive = true
                            exoPlayer.setPlaybackParameters(PlaybackParameters(2.0f))
                        }
                    }
                )
            }
            .pointerInput(isLocked, containerWidthPx, containerHeightPx, duration) {
                if (isLocked) return@pointerInput
                var gestureKind = 0 // 0=none, 1=seek, 2=brightness, 3=volume
                var startBrightness = 0.5f
                var startVolume = 0
                var maxVolume = 15
                var startPosMs = 0L
                var dragSeekMs = 0L
                var accumX = 0f
                var accumY = 0f
                detectDragGestures(
                    onDragStart = { startOffset ->
                        gestureKind = 0
                        accumX = 0f
                        accumY = 0f
                        startPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                        dragSeekMs = startPosMs
                        val winAttrs = activity?.window?.attributes
                        val winBrightness = winAttrs?.screenBrightness
                        startBrightness = if (winBrightness != null && winBrightness in 0f..1f) {
                            winBrightness
                        } else {
                            runCatching {
                                android.provider.Settings.System.getInt(
                                    context.contentResolver,
                                    android.provider.Settings.System.SCREEN_BRIGHTNESS,
                                    128
                                ) / 255f
                            }.getOrDefault(0.5f).coerceIn(0.05f, 1.0f)
                        }
                        maxVolume = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                        startVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVolume / 2)
                        if (startOffset.x < containerWidthPx * 0.45f) {
                            // candidate brightness
                        }
                    },
                    onDragEnd = {
                        if (gestureKind == 1 && duration > 0L) {
                            exoPlayer.seekTo(dragSeekMs)
                            currentPosition = dragSeekMs
                            seekDraft = dragSeekMs.toFloat()
                        }
                        isSeeking = false
                        if (meterHudDragging) {
                            meterHudDragging = false
                            meterHudHideNonce++
                        }
                        gestureKind = 0
                    },
                    onDragCancel = {
                        isSeeking = false
                        if (meterHudDragging) {
                            meterHudDragging = false
                            meterHudHideNonce++
                        }
                        gestureKind = 0
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumX += dragAmount.x
                        accumY += dragAmount.y
                        if (gestureKind == 0) {
                            if (abs(accumX) < 18f && abs(accumY) < 18f) return@detectDragGestures
                            gestureKind = if (abs(accumX) > abs(accumY)) {
                                1
                            } else if (change.position.x < containerWidthPx * 0.45f) {
                                2
                            } else {
                                3
                            }
                        }
                        when (gestureKind) {
                            1 -> if (duration > 0L) {
                                val deltaMs = ((accumX / containerWidthPx.toFloat()) * 90_000f).toLong()
                                dragSeekMs = (startPosMs + deltaMs).coerceIn(0L, duration)
                                isSeeking = true
                                seekDraft = dragSeekMs.toFloat()
                                val deltaSec = ((dragSeekMs - startPosMs) / 1000L)
                                val sign = if (deltaSec >= 0) "+" else ""
                                showHud("${formatTime(dragSeekMs)} (${sign}${deltaSec} dtk)")
                            }
                            2 -> {
                                val delta = -accumY / (containerHeightPx * 0.7f)
                                val nextB = (startBrightness + delta).coerceIn(0.03f, 1.0f)
                                activity?.window?.let { w ->
                                    w.attributes = w.attributes.apply { screenBrightness = nextB }
                                }
                                meterHudType = 1
                                meterHudPercent = (nextB * 100).roundToInt().coerceIn(0, 100)
                                meterHudDragging = true
                                meterHudVisible = true
                            }
                            3 -> {
                                val delta = -accumY / (containerHeightPx * 0.7f)
                                val nextVol = (startVolume + (delta * maxVolume).roundToInt()).coerceIn(0, maxVolume)
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                isMuted = nextVol == 0
                                val pct = ((nextVol.toFloat() / maxVolume.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                                meterHudType = 2
                                meterHudPercent = pct
                                meterHudDragging = true
                                meterHudVisible = true
                            }
                        }
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = resizeMode
                    setShutterBackgroundColor(AndroidColor.BLACK)
                    setBackgroundColor(AndroidColor.BLACK)
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    applySubtitleAppearance(this, subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp, subtitleTypeface)
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { playerView ->
                playerView.player = exoPlayer
                playerView.useController = false
                playerView.resizeMode = resizeMode
                applySubtitleAppearance(playerView, subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp, subtitleTypeface)
            }
        )

        if (!isInPictureInPictureMode) {
        if (isLoading && playbackError == null) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.66f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MascotFloatAnimation(
                        modifier = Modifier.size(120.dp),
                        drawableRes = R.drawable.mascot_fox_sleeping
                    )
                    androidx.compose.material3.CircularProgressIndicator(
                        color = Color(0xFFFE6F01),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        if (isSwitchingEpisode) "Memuat episode berikutnya…" else "Menyiapkan tayangan…",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (isSpeedBoostActive) {
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 22.dp),
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(16.dp))
                    Text("2.0× Mempercepat", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        AnimatedVisibility(
            visible = doubleTapSeekSide != 0,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(220)),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(if (doubleTapSeekSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 42.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier.size(92.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        if (doubleTapSeekSide < 0) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (doubleTapSeekSide < 0) "-${doubleTapSeekSec} dtk" else "+${doubleTapSeekSec} dtk",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = meterHudVisible && meterHudType != 0,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(90)) +
                androidx.compose.animation.scaleIn(initialScale = 0.96f),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(220)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
        ) {
            val hudIcon = when {
                meterHudType == 1 && meterHudPercent < 34 -> Icons.Rounded.BrightnessLow
                meterHudType == 1 && meterHudPercent < 70 -> Icons.Rounded.BrightnessMedium
                meterHudType == 1 -> Icons.Rounded.BrightnessHigh
                meterHudPercent == 0 -> Icons.Rounded.VolumeOff
                meterHudPercent <= 50 -> Icons.Rounded.VolumeDown
                else -> Icons.Rounded.VolumeUp
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xCC141416),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x26FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = hudIcon,
                        contentDescription = if (meterHudType == 1) "Kecerahan" else "Volume",
                        tint = HimeEveAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x33FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .fillMaxWidth((meterHudPercent / 100f).coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(50))
                                .background(HimeEveAccent)
                        )
                    }
                    Text(
                        text = "${meterHudPercent}%",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.width(40.dp)
                    )
                }
            }
        }

        gestureHudText?.let { hud ->
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(bottom = 86.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.74f)
            ) {
                Text(
                    hud,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }

        autoFallbackNotice?.let { notice ->
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 66.dp),
                shape = RoundedCornerShape(50),
                color = Color(0xCC1E222B)
            ) {
                Text(
                    notice,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        playbackError?.let { message ->
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 28.dp).clip(RoundedCornerShape(24.dp))
                    .background(Color(0xE61B1B1F)).padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Video tidak dapat diputar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(message, color = Color.White.copy(alpha = 0.76f), fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            resumePosition = 0L
                            if (importedSubtitle != null) retryWithoutSubtitle = false
                            subtitleImportError = null
                            failedSourceUrls = emptySet()
                            retryNonce++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent)
                    ) {
                        Text("Coba lagi", color = MaterialTheme.colorScheme.onPrimary)
                    }
                    Button(onClick = { navController.popBackStack() }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f))) {
                        Text("Kembali", color = Color.White)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isLocked && showControls && playbackError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp)
        ) {
            Surface(
                onClick = {
                    isLocked = false
                    showControls = true
                    showHud("Kunci layar dibuka")
                },
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.68f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Buka kunci layar", tint = HimeEveAccent, modifier = Modifier.size(18.dp))
                    Text("Terkunci · Ketuk untuk buka", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        autoNextCountdownSec?.let { sec ->
            nextEpisodeItem?.let { upcoming ->
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 84.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xEB181B22),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Episode berikutnya dalam $sec dtk",
                            color = HimeEveAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Ep. ${upcoming.episodeNumber} · ${upcoming.episode.title}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { playSeriesEpisode(upcoming) },
                                colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Putar Sekarang", color = Color.White, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { autoNextCountdownSec = null },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Batal", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showControls && !isLocked && playbackError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxWidth().height(112.dp).align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)))
                )
                Box(
                    Modifier.fillMaxWidth().height(168.dp).align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))))
                )

                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerRoundButton(onClick = { navController.popBackStack() }, description = "Kembali") {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(2.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                append(activeSource?.quality?.takeIf { it.isNotBlank() } ?: "Kualitas Otomatis")
                                append("  ·  ")
                                append("${playbackSpeed}×")
                                append("  ·  ")
                                append(
                                    when (resizeMode) {
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
                                        AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Penuh"
                                        else -> "Pas"
                                    }
                                )
                            },
                            color = Color.White.copy(alpha = 0.74f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (availableSources.isNotEmpty()) {
                        Surface(
                            onClick = { showSettings = true },
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, HimeEveAccent.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Pilih Kualitas", tint = HimeEveAccent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = activeSource?.quality?.ifBlank { "HD" } ?: "HD",
                                    color = HimeEveAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (seriesEpisodes.isNotEmpty()) {
                        Surface(
                            onClick = { showEpisodeDrawer = true },
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.44f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.PlaylistPlay, contentDescription = "Daftar Episode", tint = Color.White, modifier = Modifier.size(17.dp))
                                Text("Ep", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    if (containerWidthPx >= 1100) {
                        PlayerRoundButton(
                            onClick = {
                                resizeMode = when (resizeMode) {
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                                val label = when (resizeMode) {
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom (Penuh Potong)"
                                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Penuh (Stretch)"
                                    else -> "Pas (Asli)"
                                }
                                showHud("Rasio Layar: $label")
                            },
                            description = "Rasio Layar"
                        ) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = Color.White)
                        }
                    }
                    PlayerRoundButton(
                        onClick = {
                            isLocked = true
                            showControls = true
                        },
                        description = "Kunci Layar"
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = Color.White)
                    }
                    if (containerWidthPx >= 1000) {
                        PlayerRoundButton(
                            onClick = { activity?.let { com.himeeve.app.utils.PipHelper.enterPip(it) } },
                            description = "Picture in Picture"
                        ) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null, tint = Color.White)
                        }
                    }
                    PlayerRoundButton(onClick = { showSettings = true }, description = "Pengaturan Pemutaran") {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(30.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerControlButton(
                        onClick = {
                            val next = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(next)
                            showHud("« 10 dtk")
                        },
                        icon = { tint -> Icon(Icons.Rounded.FastRewind, contentDescription = "Mundur 10 detik", tint = tint, modifier = Modifier.size(30.dp)) },
                        size = 56.dp
                    )
                    PlayerControlButton(
                        onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                        icon = { tint -> Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (isPlaying) "Jeda" else "Putar", tint = tint, modifier = Modifier.size(39.dp)) },
                        size = 78.dp,
                        background = HimeEveAccent
                    )
                    PlayerControlButton(
                        onClick = {
                            val maxDuration = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                            exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(maxDuration))
                            showHud("10 dtk »")
                        },
                        icon = { tint -> Icon(Icons.Rounded.FastForward, contentDescription = "Maju 10 detik", tint = tint, modifier = Modifier.size(30.dp)) },
                        size = 56.dp
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val next = (exoPlayer.currentPosition + 85_000L).coerceAtMost(maxDur)
                                exoPlayer.seekTo(next)
                                currentPosition = next
                                showHud("Lewati Intro (+85 dtk)")
                            },
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Text(
                                "+85 dtk Lewati Intro",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        nextEpisodeItem?.let { nextEp ->
                            Surface(
                                onClick = { playSeriesEpisode(nextEp) },
                                shape = RoundedCornerShape(50),
                                color = HimeEveAccent.copy(alpha = 0.90f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Ep. Berikutnya", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(formatTime(currentPosition), color = Color.White, fontSize = 12.sp)
                        Text(formatTime(duration), color = Color.White, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = (if (isSeeking) seekDraft else currentPosition.toFloat()).coerceIn(0f, (duration.takeIf { it > 0L } ?: 1L).toFloat()),
                            onValueChange = { value ->
                                seekDraft = value
                                isSeeking = true
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(seekDraft.toLong())
                                currentPosition = seekDraft.toLong()
                                isSeeking = false
                            },
                            valueRange = 0f..(duration.takeIf { it > 0L } ?: 1L).toFloat(),
                            colors = SliderDefaults.colors(thumbColor = HimeEveAccent, activeTrackColor = HimeEveAccent, inactiveTrackColor = Color.White.copy(alpha = 0.30f)),
                            modifier = Modifier.weight(1f)
                        )
                        PlayerRoundButton(onClick = { isMuted = !isMuted; exoPlayer.volume = if (isMuted) 0f else 1f }, description = if (isMuted) "Bunyikan" else "Bisukan") {
                            Icon(if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(3.dp))
                        PlayerRoundButton(
                            onClick = {
                                if (isFullScreen) {
                                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    isFullScreen = false
                                } else {
                                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    isFullScreen = true
                                }
                            },
                            description = if (isFullScreen) "Keluar layar penuh" else "Layar penuh lanskap"
                        ) {
                            Icon(if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
        }
    }

    if (!isInPictureInPictureMode && showEpisodeDrawer && seriesEpisodes.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { showEpisodeDrawer = false },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Daftar Episode", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                Text("${seriesEpisodes.size} episode tersedia", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(seriesEpisodes, key = { idx, item -> "${item.tracking.progressKey}_$idx" }) { _, item ->
                        val isCurrent = item.episode.id == episodeTracking?.episodeId
                        val epProgress = movieViewModel?.state?.episodeProgress?.get(item.tracking.progressKey)
                        val isWatched = epProgress?.watched == true
                        Surface(
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (!isCurrent) playSeriesEpisode(item)
                                else showEpisodeDrawer = false
                            }
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        "S${item.seasonNumber}:E${item.episodeNumber}",
                                        color = HimeEveAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            item.episode.title,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        item.episode.duration?.takeIf { it.isNotBlank() }?.let { dur ->
                                            Text(dur, color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (isWatched && !isCurrent) {
                                        Text(
                                            "Selesai ✓",
                                            color = Color(0xFF059669),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    } else {
                                        Text(
                                            if (isCurrent) "Sedang diputar" else "Putar",
                                            color = if (isCurrent) HimeEveAccent else HimeEveMuted,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                val frac = epProgress?.let {
                                    if (it.durationMs > 0L) (it.positionMs.toFloat() / it.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                } ?: 0f
                                if (frac > 0.02f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (isWatched) 1f else frac)
                                            .height(2.5.dp)
                                            .background(if (isWatched) Color(0xFF059669) else HimeEveAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (!isInPictureInPictureMode && showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Pengaturan Pemutaran", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                    Text("Atur kecepatan, rasio layar, kualitas, dan subtitle", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kecepatan Putar", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        PlaybackSpeeds.forEach { speed ->
                            FilterChip(
                                selected = playbackSpeed == speed,
                                onClick = {
                                    playbackSpeed = speed
                                    exoPlayer.setPlaybackParameters(PlaybackParameters(speed))
                                },
                                label = { Text(if (speed == 1f) "1×" else "${speed}×") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HimeEveAccent,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rasio Layar", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AspectRatioFrameLayout.RESIZE_MODE_FIT to "Pas",
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom",
                            AspectRatioFrameLayout.RESIZE_MODE_FILL to "Penuh"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = resizeMode == mode,
                                onClick = { resizeMode = mode },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HimeEveAccent,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                if (availableSources.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Kualitas Video", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                        availableSources.forEach { source ->
                            val selected = source.url.orEmpty() == activeSource?.url.orEmpty()
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (!selected) {
                                        resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                                        retryWithoutSubtitle = false
                                        subtitleImportError = null
                                        activeSource = source
                                    }
                                    showSettings = false
                                    showControls = true
                                }
                            ) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(source.quality.orEmpty().ifBlank { "Otomatis" }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                        if (source.type.orEmpty().isNotBlank()) Text(source.type.orEmpty().uppercase(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Kualitas Video", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                        Text(activeSource?.quality ?: "Otomatis", style = MaterialTheme.typography.bodyMedium, color = HimeEveMuted)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Subtitle", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                        Text(
                            when {
                                subtitleMode == SubtitleMode.OFF -> "Subtitle dimatikan"
                                retryWithoutSubtitle -> "Subtitle gagal dimuat; video diputar tanpa subtitle"
                                subtitleTrackOptions.isEmpty() && importedSubtitle == null -> "Sumber ini belum memiliki track subtitle bawaan"
                                importedSubtitle != null && !retryWithoutSubtitle -> "${importedSubtitle?.displayName} aktif"
                                subtitleTrackOptions.isNotEmpty() -> "${subtitleTrackOptions.size} track tersedia"
                                else -> "Pilih track subtitle atau muat file subtitle"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = HimeEveMuted
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = subtitleMode == SubtitleMode.AUTO,
                            onClick = {
                                subtitleMode = SubtitleMode.AUTO
                                selectedSubtitleTrackId = null
                                if (retryWithoutSubtitle && importedSubtitle != null) {
                                    resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                                    retryWithoutSubtitle = false
                                    subtitleImportError = null
                                    retryNonce++
                                } else {
                                    subtitleImportError = null
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .build()
                                }
                            },
                            label = { Text("Otomatis") },
                            leadingIcon = if (subtitleMode == SubtitleMode.AUTO) ({ Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }) else null
                        )
                        FilterChip(
                            selected = subtitleMode == SubtitleMode.OFF,
                            onClick = {
                                subtitleMode = SubtitleMode.OFF
                                selectedSubtitleTrackId = null
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                            },
                            label = { Text("Mati") },
                            leadingIcon = if (subtitleMode == SubtitleMode.OFF) ({ Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }) else null
                        )
                    }

                    if (rawImportedSubtitle != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Sinkronisasi Subtitle", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        if (subtitleOffsetMs == 0L) "0 dtk" else String.format(Locale.US, "%+.1f dtk", subtitleOffsetMs / 1000f),
                                        color = HimeEveAccent,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { applySubtitleSyncOffset(subtitleOffsetMs - 500L) }, modifier = Modifier.weight(1f)) {
                                        Text("-0.5 dtk")
                                    }
                                    TextButton(onClick = { applySubtitleSyncOffset(0L) }, enabled = subtitleOffsetMs != 0L) {
                                        Text("Reset")
                                    }
                                    OutlinedButton(onClick = { applySubtitleSyncOffset(subtitleOffsetMs + 500L) }, modifier = Modifier.weight(1f)) {
                                        Text("+0.5 dtk")
                                    }
                                }
                            }
                        }
                    }

                    if (subtitleTrackOptions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("Track Tersedia", style = MaterialTheme.typography.labelLarge, color = HimeEveMuted)
                            subtitleTrackOptions.forEach { option ->
                                val selected = subtitleMode != SubtitleMode.OFF && selectedSubtitleTrackId == option.id
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(13.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        subtitleMode = SubtitleMode.MANUAL
                                        selectedSubtitleTrackId = option.id
                                        subtitleImportError = null
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .addOverride(TrackSelectionOverride(option.trackGroup, listOf(option.trackIndex)))
                                            .build()
                                    }
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(10.dp))
                                        Text(option.label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
                                        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    if (isLoadingRemoteSubtitles || remoteSubtitles.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Subtitle Online (OpenSubtitles v3)", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                if (isLoadingRemoteSubtitles && remoteSubtitles.isEmpty()) {
                                    Text("Mencari subtitle Indonesia / Inggris…", color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    remoteSubtitles.forEach { track ->
                                        val isApplying = applyingRemoteSubtitleId == track.id
                                        val langLabel = when (track.language) {
                                            "ind", "id" -> "Indonesia (IND)"
                                            "msa", "may", "ms" -> "Melayu (MSA)"
                                            "eng", "en" -> "English (ENG)"
                                            "jpn", "ja" -> "日本語 (JPN)"
                                            else -> track.language.uppercase()
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().clickable(enabled = !isApplying) {
                                                coroutineScope.launch {
                                                    applyingRemoteSubtitleId = track.id
                                                    subtitleImportError = null
                                                    runCatching {
                                                        val file = withContext(Dispatchers.IO) {
                                                            val req = okhttp3.Request.Builder()
                                                                .url(track.url)
                                                                .header("User-Agent", HimeEveHttpClient.APP_USER_AGENT)
                                                                .build()
                                                            HimeEveHttpClient.apiClient.newCall(req).execute().use { resp ->
                                                                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                                                                val bytes = resp.body?.bytes() ?: throw IllegalStateException("Kosong")
                                                                val outFile = java.io.File(context.cacheDir, "osv3_${track.language}_${track.id.hashCode()}.srt")
                                                                outFile.writeBytes(bytes)
                                                                outFile
                                                            }
                                                        }
                                                        subtitleOffsetMs = 0L
                                                        val imported = SubtitleFileSupport.ImportedSubtitle(
                                                            file = file,
                                                            displayName = "OpenSubtitles · $langLabel",
                                                            mimeType = androidx.media3.common.MimeTypes.APPLICATION_SUBRIP
                                                        )
                                                        rawImportedSubtitle = imported
                                                        retryWithoutSubtitle = false
                                                        importedSubtitle = imported
                                                        subtitleMode = SubtitleMode.AUTO
                                                        resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                                                        retryNonce++
                                                    }.onFailure { err ->
                                                        subtitleImportError = "Gagal memuat subtitle: ${err.message ?: "Error"}"
                                                    }
                                                    applyingRemoteSubtitleId = null
                                                }
                                            }
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Text(langLabel, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                                                if (isApplying) {
                                                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Text("Pasang", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Tambah File Subtitle", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text("SRT · VTT · TTML · DFXP · ASS · SSA", color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(
                                    onClick = { subtitlePicker.launch(arrayOf("*/*")) },
                                    enabled = !isImportingSubtitle
                                ) {
                                    if (isImportingSubtitle) {
                                        androidx.compose.material3.CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp), strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (importedSubtitle == null) "Pilih" else "Ganti")
                                }
                            }
                            importedSubtitle?.let { imported ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = HimeEveAccent)
                                    Spacer(Modifier.width(8.dp))
                                    Text(imported.displayName, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TextButton(onClick = {
                                        rawImportedSubtitle = null
                                        importedSubtitle = null
                                        subtitleOffsetMs = 0L
                                        retryWithoutSubtitle = false
                                        subtitleImportError = null
                                        selectedSubtitleTrackId = null
                                        subtitleMode = SubtitleMode.AUTO
                                        resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                                        retryNonce++
                                    }) { Text("Hapus") }
                                }
                                if (retryWithoutSubtitle) {
                                    TextButton(onClick = {
                                        resumePosition = exoPlayer.currentPosition.coerceAtLeast(0L)
                                        subtitleMode = SubtitleMode.AUTO
                                        retryWithoutSubtitle = false
                                        subtitleImportError = null
                                        selectedSubtitleTrackId = null
                                        retryNonce++
                                    }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Coba lagi dengan subtitle")
                                    }
                                }
                            }
                            subtitleImportError?.let { error ->
                                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tampilan Subtitle", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                    Surface(
                        color = Color(subtitleBackgroundColor),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Text(
                                "Pratinjau Subtitle · HimeEve",
                                color = Color(subtitleTextColor),
                                fontSize = subtitleSizeSp.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = subtitleTypeface?.let { FontFamily(it) } ?: FontFamily.Default,
                                maxLines = 2
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Ukuran Teks", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                            Text("${subtitleSizeSp.toInt()} sp", color = HimeEveMuted, style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(
                            value = subtitleSizeSp,
                            onValueChange = { subtitleSizeSp = it.coerceIn(16f, 36f) },
                            valueRange = 16f..36f,
                            steps = 19,
                            colors = SliderDefaults.colors(thumbColor = HimeEveAccent, activeTrackColor = HimeEveAccent)
                        )
                    }

                    SubtitleColorSelector(
                        title = "Warna Teks",
                        selectedColor = subtitleTextColor,
                        options = subtitleTextColors,
                        onSelect = { subtitleTextColor = it }
                    )
                    SubtitleColorSelector(
                        title = "Warna Latar",
                        selectedColor = subtitleBackgroundColor,
                        options = subtitleBackgroundColors,
                        onSelect = { subtitleBackgroundColor = it }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Font Khusus", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                                Text(
                                    subtitleFontName ?: "Gunakan font bawaan pemutar",
                                    color = HimeEveMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { fontPicker.launch(arrayOf("*/*")) },
                                enabled = !isImportingFont
                            ) {
                                if (isImportingFont) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp), strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.FontDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (subtitleFontName == null) "Unggah" else "Ganti")
                            }
                        }
                        if (subtitleFontName != null) {
                            TextButton(onClick = {
                                SubtitleFileSupport.removeStoredFont(context)
                                subtitleTypeface = null
                                subtitleFontName = null
                                fontImportError = null
                            }) { Text("Hapus font khusus") }
                        }
                        fontImportError?.let { error ->
                            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    TextButton(onClick = {
                        subtitleTextColor = DEFAULT_SUBTITLE_TEXT_COLOR
                        subtitleBackgroundColor = DEFAULT_SUBTITLE_BACKGROUND_COLOR
                        subtitleSizeSp = DEFAULT_SUBTITLE_SIZE_SP
                        SubtitleFileSupport.removeStoredFont(context)
                        subtitleTypeface = null
                        subtitleFontName = null
                        fontImportError = null
                    }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Atur Ulang Tampilan")
                    }
                }

            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun applySubtitleAppearance(
    playerView: PlayerView,
    textColor: Int,
    backgroundColor: Int,
    sizeSp: Float,
    typeface: Typeface?
) {
    playerView.subtitleView?.apply {
        // Ignore styling embedded in SRT/ASS/TTML cues so the user's settings are consistent.
        setApplyEmbeddedStyles(false)
        setApplyEmbeddedFontSizes(false)
        setStyle(
            CaptionStyleCompat(
                textColor,
                backgroundColor,
                AndroidColor.TRANSPARENT,
                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                if (textColor == AndroidColor.BLACK) AndroidColor.WHITE else AndroidColor.BLACK,
                typeface
            )
        )
        setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp.coerceIn(16f, 36f))
        setBottomPaddingFraction(0.08f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleColorSelector(
    title: String,
    selectedColor: Int,
    options: List<SubtitleColorOption>,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val selected = selectedColor == option.color
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(option.color) }
                        .padding(3.dp)
                ) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(option.color))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) HimeEveAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            val checkTint = if (
                                option.color == AndroidColor.WHITE || option.color == AndroidColor.TRANSPARENT
                            ) Color.Black else Color.White
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = checkTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(option.label, color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun PlayerRoundButton(
    onClick: () -> Unit,
    description: String,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(42.dp).clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.38f))
            .semantics { contentDescription = description }
    ) { content() }
}

@Composable
private fun PlayerControlButton(
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    size: Dp,
    background: Color = Color.Black.copy(alpha = 0.42f)
) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { icon(Color.White) }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, remainingMinutes, seconds)
    else String.format(Locale.US, "%02d:%02d", remainingMinutes, seconds)
}

/**
 * Extracts the `Edge-Cache-Cookie` header required by the VidPrime CDN from the
 * resolved stream URL. The cookie is stored in the `vcookie` query parameter
 * (URL-encoded); older wrapper URLs carry it as base64 JSON in `blob`.
 */
private fun extractVidPrimeCookie(url: String): String {
    return runCatching {
        // `vcookie` carries the cookie URL-encoded (see VidPrimeAdapter.appendCookieParam).
        val vcookie = url.substringAfter("vcookie=", "").substringBefore("&")
        if (vcookie.isNotBlank()) {
            val cookie = java.net.URLDecoder.decode(vcookie, "UTF-8").trim()
            if (cookie.isNotBlank()) return@runCatching cookie
        }
        // Legacy format: blob= base64 JSON in the original wrapper URL.
        val blob = url.substringAfter("blob=", "").substringBefore("&")
        if (blob.isBlank()) return@runCatching ""
        val decoded = String(android.util.Base64.decode(blob, android.util.Base64.DEFAULT), Charsets.UTF_8)
        org.json.JSONObject(decoded).optString("cookie", "").trim()
    }.getOrDefault("")
}
