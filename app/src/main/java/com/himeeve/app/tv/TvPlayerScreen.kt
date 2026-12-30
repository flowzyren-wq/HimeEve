package com.himeeve.app.tv

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.net.Uri
import android.util.TypedValue
import android.view.KeyEvent
import android.view.WindowManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.navigation.NavHostController
import com.himeeve.app.TvMainActivity
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.models.Source
import com.himeeve.app.utils.EpisodeTrackerManager
import com.himeeve.app.utils.EpisodeTrackingLaunch
import com.himeeve.app.utils.SubtitleFileSupport
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.Locale

private data class TvPlayerSource(
    val id: Int,
    val label: String,
    val type: String,
    val url: String
) {
    fun toSource() = Source(id, label, type, url)
}

private data class TvTrackOption(
    val group: Tracks.Group,
    val index: Int,
    val label: String,
    val selected: Boolean
)

private data class TvCaptionColor(val title: String, val color: Int)

private val tvCaptionColors = listOf(
    TvCaptionColor("White", AndroidColor.WHITE),
    TvCaptionColor("Yellow", AndroidColor.rgb(255, 230, 128)),
    TvCaptionColor("Cyan", AndroidColor.rgb(130, 225, 255)),
    TvCaptionColor("Mint", AndroidColor.rgb(147, 240, 190)),
    TvCaptionColor("Pink", AndroidColor.rgb(255, 170, 205)),
    TvCaptionColor("Black", AndroidColor.BLACK)
)

private val tvCaptionBackgrounds = listOf(
    TvCaptionColor("Transparent", AndroidColor.TRANSPARENT),
    TvCaptionColor("Dark", 0x99000000.toInt()),
    TvCaptionColor("Strong", 0xDD000000.toInt()),
    TvCaptionColor("Navy", 0xCC122033.toInt()),
    TvCaptionColor("White", 0xCCFFFFFF.toInt())
)

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun TvPlayerScreen(
    activity: TvMainActivity,
    title: String,
    url: String,
    sourcesJson: String,
    offline: Boolean,
    tracking: EpisodeTrackingLaunch?,
    movieViewModel: MovieViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fallbackUrl = url.trim()
    val availableSources = remember(sourcesJson, fallbackUrl) {
        val parsed = runCatching {
            val array = JSONArray(sourcesJson)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val candidateUrl = item.optString("url").trim()
                    if (candidateUrl.startsWith("http://", true) || candidateUrl.startsWith("https://", true)) {
                        add(
                            TvPlayerSource(
                                id = item.optInt("id", i),
                                label = item.optString("quality", "Auto").ifBlank { "Auto" },
                                type = item.optString("type", ""),
                                url = candidateUrl
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
        (parsed.ifEmpty {
            if (fallbackUrl.startsWith("http://", true) || fallbackUrl.startsWith("https://", true)) {
                listOf(TvPlayerSource(0, "Auto", "", fallbackUrl))
            } else emptyList()
        }).distinctBy { it.url }
    }

    var activeSource by remember(availableSources) {
        mutableStateOf(availableSources.firstOrNull { it.url == fallbackUrl } ?: availableSources.firstOrNull())
    }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showCaptionsDialog by remember { mutableStateOf(false) }
    var showSubtitleStyleDialog by remember { mutableStateOf(false) }
    var showAspectDialog by remember { mutableStateOf(false) }
    var selectedTrackOptions by remember { mutableStateOf<List<TvTrackOption>>(emptyList()) }
    var selectedTextTrackOptions by remember { mutableStateOf<List<TvTrackOption>>(emptyList()) }
    var importedSubtitle by remember { mutableStateOf<SubtitleFileSupport.ImportedSubtitle?>(null) }
    var importedFont by remember { mutableStateOf<File?>(null) }
    var subtitleTextColor by remember { mutableStateOf(AndroidColor.WHITE) }
    var subtitleBackgroundColor by remember { mutableStateOf(0x99000000.toInt()) }
    var subtitleSizeSp by remember { mutableFloatStateOf(24f) }
    var subtitleTypeface by remember { mutableStateOf<Typeface?>(null) }
    var resumePosition by remember { mutableLongStateOf(0L) }
    var progressReady by remember { mutableStateOf(tracking == null) }
    var playerViewState by remember { mutableStateOf<PlayerView?>(null) }
    val firstControlFocus = remember { FocusRequester() }
    val playerFocus = remember { FocusRequester() }
    val backButtonFocus = remember { FocusRequester() }
    val retryButtonFocus = remember { FocusRequester() }
    var controlsHaveFocus by remember { mutableStateOf(false) }
    var backButtonHasFocus by remember { mutableStateOf(false) }
    var bottomControlsHaveFocus by remember { mutableStateOf(false) }

    val activeUrl = activeSource?.url.orEmpty()
    val vidPrimeCookie = if (activeUrl.contains("vcookie=", ignoreCase = true)) {
        extractVidPrimeCookieForTv(activeUrl)
    } else ""
    val vidPrimeHost = when {
        activeUrl.contains("hakunaymatata.com", ignoreCase = true) -> "hakunaymatata.com"
        activeUrl.contains("hscow.com", ignoreCase = true) -> "hscow.com"
        else -> ""
    }
    val player = remember(context, offline, vidPrimeHost, vidPrimeCookie) {
        val dataSourceFactory = if (vidPrimeHost.isNotEmpty() || vidPrimeCookie.isNotEmpty()) {
            HimeEveDownloadManager.playbackDataSourceFactoryWithHeaders(
                context = context,
                forceOffline = offline,
                cookieHeader = vidPrimeCookie,
                hostPrefix = vidPrimeHost,
                referer = if (vidPrimeHost.isNotEmpty()) "https://vidprime.top/" else ""
            )
        } else {
            HimeEveDownloadManager.playbackDataSourceFactory(context, offline)
        }
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(HimeEveDownloadManager.createFastLoadControl())
            .build()
            .apply {
                setSeekParameters(SeekParameters.CLOSEST_SYNC)
                setHandleAudioBecomingNoisy(true)
                setPlaybackParameters(PlaybackParameters(1f))
            }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { SubtitleFileSupport.importSubtitle(context, uri) }
                }
                result.onSuccess { importedSubtitle = it }
                    .onFailure { errorMessage = it.message ?: "Could not import subtitle." }
            }
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { SubtitleFileSupport.importFont(context, uri) }
                }
                result.onSuccess {
                    importedFont = it.file
                    subtitleTypeface = runCatching { Typeface.createFromFile(it.file) }.getOrNull()
                }.onFailure { errorMessage = it.message ?: "Could not import subtitle font." }
            }
        }
    }

    LaunchedEffect(tracking?.progressKey) {
        if (tracking == null) {
            progressReady = true
            return@LaunchedEffect
        }
        progressReady = false
        val saved = withContext(Dispatchers.IO) {
            EpisodeTrackerManager.getProgress(context.applicationContext, tracking.progressKey)
        }
        resumePosition = saved?.takeUnless { it.watched }?.positionMs ?: 0L
        progressReady = true
    }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("himeeve_tv_subtitles", Context.MODE_PRIVATE)
        subtitleTextColor = prefs.getInt("text_color", AndroidColor.WHITE)
        subtitleBackgroundColor = prefs.getInt("background_color", 0x99000000.toInt())
        subtitleSizeSp = prefs.getFloat("size_sp", 24f).coerceIn(16f, 36f)
        val storedFont = withContext(Dispatchers.IO) { SubtitleFileSupport.findStoredFont(context) }
        if (storedFont != null) {
            importedFont = storedFont
            subtitleTypeface = runCatching { Typeface.createFromFile(storedFont) }.getOrNull()
        }
    }

    LaunchedEffect(activeSource?.url, importedSubtitle, progressReady) {
        if (!progressReady) return@LaunchedEffect
        val source = activeSource
        if (source == null) {
            errorMessage = "No playable stream URL was provided by the catalogue."
            isBuffering = false
            return@LaunchedEffect
        }
        // Strip the `vcookie` query param; the data source sends it as the Cookie header.
        val playableUrl = source.url.substringBefore("vcookie=").trimEnd('?', '&')
        val uri = runCatching { Uri.parse(playableUrl) }.getOrNull()
        if (uri == null || uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https")) {
            errorMessage = "Unsupported stream URL. An HTTP or HTTPS media link is required."
            isBuffering = false
            return@LaunchedEffect
        }
        errorMessage = null
        isBuffering = true
        try {
            val subtitleConfigurations = importedSubtitle?.let { subtitle ->
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(subtitle.file))
                        .setMimeType(subtitle.mimeType)
                        .setLanguage("und")
                        .setLabel(subtitle.displayName)
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            }.orEmpty()
            val mediaItem = MediaItem.Builder()
                .setUri(uri)
                .setSubtitleConfigurations(subtitleConfigurations)
                .apply {
                    HimeEveDownloadManager.inferMimeType(source.url, source.type)?.let(::setMimeType)
                }
                .build()
            player.setMediaItem(mediaItem, if (currentPosition > 0L) currentPosition else resumePosition)
            player.prepare()
            player.playWhenReady = true
            player.setPlaybackParameters(PlaybackParameters(playbackSpeed))
        } catch (error: Exception) {
            isBuffering = false
            errorMessage = "Unable to start this stream: ${error.message ?: "Unknown playback error"}"
        }
    }

    DisposableEffect(player, activity) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // A TV app must not continue audible/video playback after it leaves foreground.
                player.pause()
            }
        }
        activity.lifecycle.addObserver(lifecycleObserver)
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
                if (playbackState == Player.STATE_ENDED) {
                    tracking?.let { episode ->
                        val endPosition = player.duration.coerceAtLeast(player.currentPosition).coerceAtLeast(0L)
                        val length = player.duration.coerceAtLeast(0L)
                        activity.lifecycleScope.launch(Dispatchers.IO) {
                            EpisodeTrackerManager.recordPlayback(
                                context.applicationContext,
                                episode,
                                endPosition,
                                length,
                                completed = true
                            )
                            withContext(Dispatchers.Main) {
                                movieViewModel.refreshEpisodeProgress(context, episode.seriesId)
                            }
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = error.message ?: "The selected stream could not be played."
            }

            override fun onTracksChanged(tracks: Tracks) {
                val textTracks = mutableListOf<TvTrackOption>()
                val audioTracks = mutableListOf<TvTrackOption>()
                tracks.groups.forEach { group ->
                    val target = when (group.type) {
                        C.TRACK_TYPE_TEXT -> textTracks
                        C.TRACK_TYPE_AUDIO -> audioTracks
                        else -> null
                    } ?: return@forEach
                    for (index in 0 until group.length) {
                        if (!group.isTrackSupported(index)) continue
                        val format = group.getTrackFormat(index)
                        val language = format.language
                            ?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }
                            ?.uppercase(Locale.ROOT)
                        val label = listOfNotNull(format.label?.takeIf { it.isNotBlank() }, language)
                            .distinct().joinToString(" · ")
                            .ifBlank { if (group.type == C.TRACK_TYPE_TEXT) "Subtitle ${target.size + 1}" else "Audio ${target.size + 1}" }
                        target += TvTrackOption(group, index, label, group.isTrackSelected(index))
                    }
                }
                selectedTextTrackOptions = textTracks
                selectedTrackOptions = audioTracks
            }
        }
        player.addListener(listener)
        playerViewState?.let { view ->
            view.setPlayer(player)
            view.useController = false
        }
        onDispose {
            player.removeListener(listener)
            activity.lifecycle.removeObserver(lifecycleObserver)
            playerViewState?.setPlayer(null)
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            tracking?.let { episode ->
                val position = player.currentPosition.coerceAtLeast(0L)
                val duration = player.duration.coerceAtLeast(0L)
                activity.lifecycleScope.launch(Dispatchers.IO) {
                    EpisodeTrackerManager.recordPlayback(context.applicationContext, episode, position, duration)
                }
            }
            player.release()
            activity.lifecycleScope.launch(Dispatchers.IO) {
                SubtitleFileSupport.cleanupStoredSubtitles(context.applicationContext)
            }
        }
    }

    LaunchedEffect(player) {
        while (true) {
            currentPosition = player.currentPosition.coerceAtLeast(0L)
            totalDuration = player.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
            delay(700)
        }
    }

    LaunchedEffect(player, tracking, isPlaying) {
        if (tracking == null || !isPlaying) return@LaunchedEffect
        while (isPlaying) {
            delay(5_000)
            val position = player.currentPosition.coerceAtLeast(0L)
            val duration = player.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
            withContext(Dispatchers.IO) {
                EpisodeTrackerManager.recordPlayback(context.applicationContext, tracking, position, duration)
            }
        }
    }

    LaunchedEffect(playerViewState) {
        if (playerViewState != null) runCatching { playerFocus.requestFocus() }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    BackHandler {
        when {
            showQualityDialog -> showQualityDialog = false
            showSpeedDialog -> showSpeedDialog = false
            showCaptionsDialog -> showCaptionsDialog = false
            showSubtitleStyleDialog -> showSubtitleStyleDialog = false
            showAspectDialog -> showAspectDialog = false
            else -> onBack()
        }
    }

    val exoPlayer = player

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocus)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                val modalOpen = showQualityDialog || showSpeedDialog || showCaptionsDialog ||
                    showSubtitleStyleDialog || showAspectDialog
                if (modalOpen) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        if (player.isPlaying) player.pause() else player.play()
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY -> { player.play(); true }
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> { player.pause(); true }
                    KeyEvent.KEYCODE_MEDIA_STOP -> { player.pause(); player.seekTo(0L); true }
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { seekBy(player, 30_000L); true }
                    KeyEvent.KEYCODE_MEDIA_REWIND -> { seekBy(player, -10_000L); true }
                    KeyEvent.KEYCODE_MEDIA_NEXT -> { seekBy(player, 30_000L); true }
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { seekBy(player, -10_000L); true }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_BUTTON_SELECT,
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (controlsHaveFocus) false else {
                            if (player.isPlaying) player.pause() else player.play()
                            true
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (controlsHaveFocus) false else { seekBy(player, -10_000L); true }
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (controlsHaveFocus) false else { seekBy(player, 30_000L); true }
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        when {
                            !controlsHaveFocus -> {
                                if (errorMessage != null) retryButtonFocus.requestFocus()
                                else firstControlFocus.requestFocus()
                                true
                            }
                            backButtonHasFocus -> {
                                if (errorMessage != null) retryButtonFocus.requestFocus()
                                else firstControlFocus.requestFocus()
                                true
                            }
                            else -> false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        when {
                            bottomControlsHaveFocus -> {
                                backButtonFocus.requestFocus()
                                true
                            }
                            backButtonHasFocus -> {
                                playerFocus.requestFocus()
                                true
                            }
                            !controlsHaveFocus -> {
                                backButtonFocus.requestFocus()
                                true
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    setPlayer(exoPlayer)
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(AndroidColor.BLACK)
                    setBackgroundColor(AndroidColor.BLACK)
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    isFocusable = false
                    isFocusableInTouchMode = false
                    playerViewState = this
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.setPlayer(exoPlayer)
                view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                playerViewState = view
                applyTvSubtitleStyle(view, subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp, subtitleTypeface)
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusGroup()
                .onFocusChanged { controlsHaveFocus = it.hasFocus }
                .padding(horizontal = 44.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                TvActionButton(
                    "Back",
                    onClick = onBack,
                    modifier = Modifier
                        .focusRequester(backButtonFocus)
                        .onFocusChanged { backButtonHasFocus = it.isFocused }
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    androidx.compose.material3.Text(
                        title.ifBlank { "HimeEve" },
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    androidx.compose.material3.Text(
                        if (offline) "OFFLINE PLAYBACK" else "NOW PLAYING",
                        color = TvMuted,
                        fontSize = 11.sp,
                        letterSpacing = 1.3.sp
                    )
                }
                androidx.compose.material3.Text(
                    if (isBuffering) "BUFFERING…" else if (isPlaying) "PLAYING" else "PAUSED",
                    color = if (isBuffering) Color(0xFFFFD27A) else TvAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (errorMessage != null) {
                Column(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xF01B202B))
                        .padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    androidx.compose.material3.Text("Playback failed", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    androidx.compose.material3.Text(errorMessage.orEmpty(), color = TvMuted, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton("Retry", onClick = {
                            errorMessage = null
                            activeSource?.let { source ->
                                player.setMediaItem(MediaItem.fromUri(source.url), currentPosition)
                                player.prepare()
                                player.play()
                            }
                        }, primary = true, modifier = Modifier.focusRequester(retryButtonFocus))
                        TvActionButton("Back", onClick = onBack)
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xE610141D))
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.material3.Text(formatTvTime(currentPosition), color = Color.White, fontSize = 13.sp)
                    androidx.compose.material3.Text(formatTvTime(totalDuration), color = TvMuted, fontSize = 13.sp)
                }
                TvProgressBar(
                    progress = if (totalDuration > 0L) currentPosition.toFloat() / totalDuration else 0f,
                    modifier = Modifier.fillMaxWidth(),
                    barHeight = 5.dp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .focusGroup()
                        .onFocusChanged { bottomControlsHaveFocus = it.hasFocus },
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionButton(if (isPlaying) "Pause" else "Play", onClick = {
                        if (player.isPlaying) player.pause() else player.play()
                    }, primary = true, modifier = Modifier.focusRequester(firstControlFocus))
                    TvActionButton("-10 sec", onClick = { seekBy(player, -10_000L) })
                    TvActionButton("+30 sec", onClick = { seekBy(player, 30_000L) })
                    TvActionButton("Quality", onClick = { showQualityDialog = true }, enabled = availableSources.size > 1)
                    TvActionButton("Speed", onClick = { showSpeedDialog = true })
                    TvActionButton("Audio / CC", onClick = { showCaptionsDialog = true })
                    TvActionButton("Subtitle file", onClick = { subtitlePicker.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream")) })
                    TvActionButton("Subtitle style", onClick = { showSubtitleStyleDialog = true })
                    TvActionButton("Screen fit", onClick = { showAspectDialog = true })
                }
            }
        }

        if (showQualityDialog) {
            TvPlayerDialog("Select quality", onDismiss = { showQualityDialog = false }) {
                availableSources.forEach { source ->
                    TvDialogChoice(
                        title = source.label,
                        subtitle = source.type.ifBlank { "Streaming source" },
                        selected = source.url == activeSource?.url
                    ) {
                        val position = player.currentPosition.coerceAtLeast(0L)
                        activeSource = source
                        currentPosition = position
                        showQualityDialog = false
                    }
                }
            }
        }

        if (showSpeedDialog) {
            TvPlayerDialog("Playback speed", onDismiss = { showSpeedDialog = false }) {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { speed ->
                    TvDialogChoice("${speed}x", selected = playbackSpeed == speed) {
                        playbackSpeed = speed
                        player.setPlaybackParameters(PlaybackParameters(speed))
                        showSpeedDialog = false
                    }
                }
            }
        }

        if (showCaptionsDialog) {
            TvPlayerDialog("Audio and subtitles", onDismiss = { showCaptionsDialog = false }) {
                TvDialogChoice("Subtitles off", selected = C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes) {
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                    showCaptionsDialog = false
                }
                selectedTextTrackOptions.forEach { option ->
                    TvDialogChoice("Subtitle · ${option.label}", selected = option.selected) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .addOverride(TrackSelectionOverride(option.group.mediaTrackGroup, listOf(option.index)))
                            .build()
                        showCaptionsDialog = false
                    }
                }
                androidx.compose.material3.Text("Audio", color = TvAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                selectedTrackOptions.forEach { option ->
                    TvDialogChoice("Audio · ${option.label}", selected = option.selected) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                            .addOverride(TrackSelectionOverride(option.group.mediaTrackGroup, listOf(option.index)))
                            .build()
                        showCaptionsDialog = false
                    }
                }
                if (selectedTextTrackOptions.isEmpty() && selectedTrackOptions.isEmpty()) {
                    androidx.compose.material3.Text("No alternative audio or subtitle tracks are available in this stream.", color = TvMuted, fontSize = 14.sp)
                }
            }
        }

        if (showSubtitleStyleDialog) {
            TvPlayerDialog("Subtitle appearance", onDismiss = { showSubtitleStyleDialog = false }) {
                androidx.compose.material3.Text("Text color", color = TvMuted, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    tvCaptionColors.forEach { option ->
                        TvActionButton(option.title, onClick = {
                            subtitleTextColor = option.color
                            saveTvSubtitlePrefs(context, subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp)
                        }, primary = subtitleTextColor == option.color)
                    }
                }
                androidx.compose.material3.Text("Background", color = TvMuted, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    tvCaptionBackgrounds.forEach { option ->
                        TvActionButton(option.title, onClick = {
                            subtitleBackgroundColor = option.color
                            saveTvSubtitlePrefs(context, subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp)
                        }, primary = subtitleBackgroundColor == option.color)
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionButton("A−", onClick = {
                        subtitleSizeSp = (subtitleSizeSp - 2f).coerceAtLeast(16f)
                        saveTvSubtitlePrefs(context, subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp)
                    })
                    androidx.compose.material3.Text("${subtitleSizeSp.toInt()} sp", color = Color.White)
                    TvActionButton("A+", onClick = {
                        subtitleSizeSp = (subtitleSizeSp + 2f).coerceAtMost(36f)
                        saveTvSubtitlePrefs(context, subtitleTextColor, subtitleBackgroundColor, subtitleSizeSp)
                    })
                    TvActionButton("Import font", onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream")) })
                    if (importedFont != null) androidx.compose.material3.Text("Custom font loaded", color = TvAccent, fontSize = 12.sp)
                }
            }
        }

        if (showAspectDialog) {
            TvPlayerDialog("Screen fit", onDismiss = { showAspectDialog = false }) {
                listOf(
                    "Fit" to AspectRatioFrameLayout.RESIZE_MODE_FIT,
                    "Fill" to AspectRatioFrameLayout.RESIZE_MODE_FILL,
                    "Zoom" to AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                ).forEach { (label, mode) ->
                    TvDialogChoice(label, selected = playerViewState?.resizeMode == mode) {
                        playerViewState?.resizeMode = mode
                        showAspectDialog = false
                    }
                }
            }
        }
    }
}

@Composable
private fun TvPlayerDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.width(850.dp).heightIn(max = 700.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF151A23))
                .verticalScroll(rememberScrollState())
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            androidx.compose.material3.Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            content()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TvActionButton("Close", onClick = onDismiss, primary = true)
            }
        }
    }
}

@Composable
private fun TvDialogChoice(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(if (selected) Color(0xFF34202C) else TvPanel)
                .padding(horizontal = 18.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                androidx.compose.material3.Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                if (!subtitle.isNullOrBlank()) androidx.compose.material3.Text(subtitle, color = TvMuted, fontSize = 12.sp)
            }
            if (selected) androidx.compose.material3.Text("SELECTED", color = TvAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun seekBy(player: ExoPlayer, deltaMs: Long) {
    val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: Long.MAX_VALUE
    player.seekTo((player.currentPosition + deltaMs).coerceIn(0L, duration))
}

private fun formatTvTime(value: Long): String {
    val seconds = (value.coerceAtLeast(0L) / 1_000L)
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val remaining = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remaining) else "%02d:%02d".format(minutes, remaining)
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun applyTvSubtitleStyle(
    playerView: PlayerView,
    textColor: Int,
    backgroundColor: Int,
    sizeSp: Float,
    typeface: Typeface?
) {
    playerView.subtitleView?.apply {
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

private fun saveTvSubtitlePrefs(context: Context, textColor: Int, backgroundColor: Int, sizeSp: Float) {
    context.getSharedPreferences("himeeve_tv_subtitles", Context.MODE_PRIVATE).edit()
        .putInt("text_color", textColor)
        .putInt("background_color", backgroundColor)
        .putFloat("size_sp", sizeSp)
        .apply()
}

/** Extracts the VidPrime CDN cookie from a `vcookie=` query param (URL-encoded). */
private fun extractVidPrimeCookieForTv(url: String): String {
    return runCatching {
        val vcookie = url.substringAfter("vcookie=", "").substringBefore("&")
        if (vcookie.isBlank()) return@runCatching ""
        java.net.URLDecoder.decode(vcookie, "UTF-8").trim()
    }.getOrDefault("")
}
