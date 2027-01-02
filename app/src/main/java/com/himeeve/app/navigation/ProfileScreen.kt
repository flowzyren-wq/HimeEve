package com.himeeve.app.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.himeeve.app.R
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.data.FirestoreSyncRepository
import com.himeeve.app.data.SocialProfileSummary
import com.himeeve.app.data.SocialRepository
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.models.DownloadItem
import com.himeeve.app.models.Movie
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.HimeEvePoster
import com.himeeve.app.ui.components.HimeEvePresetAvatarArtwork
import com.himeeve.app.ui.components.HimeEvePresetAvatars
import com.himeeve.app.ui.components.HimeEveUserAvatar
import com.himeeve.app.ui.components.bounceClick
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveCrimson
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.utils.AppReleaseInfo
import com.himeeve.app.utils.AppUpdateChecker
import com.himeeve.app.utils.HimeEvePreferences
import com.himeeve.app.utils.HimeEveSettingsSnapshot
import com.himeeve.app.utils.ProfileAvatarStorage
import com.himeeve.app.utils.WatchHistoryEntry
import com.himeeve.app.viewModel.MovieViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * LokLok-grade Profile ("Saya") hub in 100% Light Theme Material 3 Expressive.
 *
 * Includes:
 * 1. Expressive Profile Header Card with customizable gallery Banner, orange ring avatar (no pencil overlay), Edit/Masuk CTA, and per-digit NumberFlow Quick Stats
 * 2. Rich 16:9 Watch History Carousel with animated orange progress bar + remaining time
 * 3. 2x2 Quick Utility Grid (Unduhan Saya, Toko Border [ACC gate], Jadwal Rilis, Statistik Nonton)
 * 4. M3 20.dp Service & Settings Card Group with DataStore status subtitles + live Update Checker
 * 5. Zero duplicated "Koleksi Saya" menu row
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavHostController,
    movieViewModel: MovieViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = movieViewModel.state
    val initialUser = remember { FirebaseAuthRepository.currentUser(context) }
    val userFlow = remember { FirebaseAuthRepository.observeAuthState(context) }
    val user by userFlow.collectAsState(initial = initialUser)
    val settings by HimeEvePreferences.observeSettings(context)
        .collectAsState(initial = HimeEveSettingsSnapshot())

    var profileSummary by remember { mutableStateOf<SocialProfileSummary?>(null) }
    var downloadsList by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    var showFullHistorySheet by remember { mutableStateOf(false) }
    var showBorderShopDialog by remember { mutableStateOf(false) }
    var showReleaseScheduleSheet by remember { mutableStateOf(false) }
    var showWatchStatsSheet by remember { mutableStateOf(false) }
    var connectionsDialogTitle by remember { mutableStateOf<String?>(null) }
    var connectionsList by remember { mutableStateOf<List<SocialProfileSummary>>(emptyList()) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var editedDisplayName by remember { mutableStateOf("") }
    var editedBio by remember { mutableStateOf("") }
    var editedAvatarType by remember { mutableStateOf("none") }
    var editedAvatarValue by remember { mutableStateOf("") }
    var editedBannerPath by remember { mutableStateOf("") }
    var isSavingProfile by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResultInfo by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    val openEditProfile: () -> Unit = {
        val currentName = settings.profileDisplayName.ifBlank {
            user?.let { profileSummary?.displayName ?: it.displayName } ?: "Mode Tamu"
        }
        editedDisplayName = currentName
        editedBio = settings.profileBio
        editedAvatarType = settings.profileAvatarType
        editedAvatarValue = settings.profileAvatarValue
        editedBannerPath = settings.profileBannerPath
        showEditProfileSheet = true
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ProfileAvatarStorage.saveAvatarFromUri(context, uri)
                    .onSuccess { savedPath ->
                        editedAvatarType = "file"
                        editedAvatarValue = savedPath
                    }
                    .onFailure { err ->
                        Toast.makeText(context, err.message ?: "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    val pickBannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ProfileAvatarStorage.saveBanner(context, uri)
                    .onSuccess { savedPath ->
                        editedBannerPath = savedPath
                    }
                    .onFailure { err ->
                        Toast.makeText(context, err.message ?: "Gagal memuat banner", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "3.1.0"
    }

    LaunchedEffect(Unit) {
        movieViewModel.loadWatchlist(context)
        movieViewModel.loadWatchHistory(context)
        movieViewModel.refreshInboxUnreadCount(context)
        withContext(Dispatchers.IO) {
            downloadsList = runCatching { HimeEveDownloadManager.getDownloads(context) }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(user?.uid) {
        val current = user ?: run {
            profileSummary = null
            return@LaunchedEffect
        }
        FirestoreSyncRepository.upsertUserProfile(context.applicationContext, current)
        profileSummary = SocialRepository.loadProfileSummary(context.applicationContext, current)
        movieViewModel.refreshInboxUnreadCount(context)
    }

    val downloadsTotalBytes = remember(downloadsList) {
        downloadsList.sumOf { item ->
            item.bytesDownloaded.coerceAtLeast(item.contentLength.coerceAtLeast(0L))
        }
    }
    val completedWatchCount = remember(state.watchHistory) {
        state.watchHistory.count { it.progressFraction >= 0.9f }
    }
    val followerCount = profileSummary?.fansCount ?: 0
    val commentLikesReceived = 0
    val crystalNdBalance = remember(
        completedWatchCount,
        followerCount,
        settings.commentCrystalNdEarned,
        commentLikesReceived,
        settings.spentCrystalNd
    ) {
        val earned = (completedWatchCount * 10) +
            (followerCount * 15) +
            settings.commentCrystalNdEarned +
            (commentLikesReceived * 2)
        (earned - settings.spentCrystalNd).coerceAtLeast(0)
    }
    val equippedBorderSpec = remember(settings.equippedAvatarBorderId) {
        com.himeeve.app.ui.components.AvatarBorderCatalog.findById(settings.equippedAvatarBorderId)
    }
    val releaseScheduleMovies = remember(state.latestReleases, state.movies) {
        (state.latestReleases + state.movies)
            .distinctBy { "${it.type}_${it.id}" }
            .take(28)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HimeEveBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { navController.navigate("Inbox screen") },
                modifier = Modifier.bounceClick(pressedScale = 0.90f) { navController.navigate("Inbox screen") }
            ) {
                BadgedBox(
                    badge = {
                        if (state.inboxUnreadCount > 0) {
                            Badge(containerColor = HimeEveCrimson, contentColor = Color.White) {
                                Text(
                                    if (state.inboxUnreadCount > 99) "99+" else state.inboxUnreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                ) {
                    Icon(
                        Icons.Rounded.MailOutline,
                        contentDescription = "Inbox",
                        tint = HimeEveInk,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            Text(
                "Saya",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HimeEveInk,
                modifier = Modifier.weight(1f).padding(start = 6.dp)
            )
            IconButton(
                onClick = { navController.navigate("Settings screen") }
            ) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Pengaturan",
                    tint = HimeEveInk,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Expressive Profile Header Card + Banner + Quick Stats
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFFFFE2C8)),
            color = HimeEveSurface
        ) {
            val activeUser = user
            val resolvedDisplayName = settings.profileDisplayName.ifBlank {
                activeUser?.let { profileSummary?.displayName ?: it.displayName } ?: "Mode Tamu"
            }
            val bannerFile = remember(settings.profileBannerPath) {
                settings.profileBannerPath
                    .takeIf { it.isNotBlank() }
                    ?.let(::File)
                    ?.takeIf { it.exists() && it.length() > 0L }
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                // Banner Header (148.dp, ContentScale.Crop, dark-slate default gradient + soft bottom scrim)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1A202C),
                                    Color(0xFF283142),
                                    Color(0xFF334155)
                                )
                            )
                        )
                        .testTag("profile_banner_header")
                ) {
                    if (bannerFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(bannerFile)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Banner Profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.55f to Color.Black.copy(alpha = if (bannerFile != null) 0.10f else 0.04f),
                                    1f to Color.White
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = if (equippedBorderSpec != null) 102.dp else 112.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .testTag("profile_avatar_button")
                                .clickable { openEditProfile() }
                        ) {
                            HimeEveUserAvatar(
                                displayName = resolvedDisplayName,
                                avatarType = settings.profileAvatarType,
                                avatarValue = settings.profileAvatarValue,
                                size = if (equippedBorderSpec != null) 86.dp else 68.dp,
                                ringColor = Color(0xFFFE6F01),
                                showRing = equippedBorderSpec == null,
                                borderSpec = equippedBorderSpec,
                                isGuest = activeUser == null
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = resolvedDisplayName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = HimeEveInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (activeUser == null) {
                                Text(
                                    text = "${state.watchHistory.size} Judul Ditonton • ${state.watchlistMovies.size} Koleksi",
                                    fontSize = 12.sp,
                                    color = HimeEveMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                val handleOrEmail = profileSummary?.username?.takeIf { it.isNotBlank() }
                                    ?: activeUser.identifier
                                Text(
                                    text = handleOrEmail,
                                    fontSize = 12.sp,
                                    color = HimeEveMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${profileSummary?.followingCount ?: 0} Mengikuti",
                                        fontSize = 11.sp,
                                        color = HimeEveMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.clickable {
                                            scope.launch {
                                                connectionsList = SocialRepository.listConnections(context, fansMode = false)
                                                connectionsDialogTitle = "Mengikuti"
                                            }
                                        }
                                    )
                                    Text("•", fontSize = 11.sp, color = HimeEveMuted)
                                    Text(
                                        "${profileSummary?.fansCount ?: 0} Pengikut",
                                        fontSize = 11.sp,
                                        color = HimeEveMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.clickable {
                                            scope.launch {
                                                connectionsList = SocialRepository.listConnections(context, fansMode = true)
                                                connectionsDialogTitle = "Pengikut"
                                            }
                                        }
                                    )
                                }
                            }

                            if (settings.profileBio.isNotBlank()) {
                                Text(
                                    text = settings.profileBio,
                                    fontSize = 12.sp,
                                    color = HimeEveInk.copy(alpha = 0.8f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            color = if (activeUser == null) HimeEveAccent else HimeEveAccentSoft,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .bounceClick(pressedScale = 0.94f) {
                                    if (activeUser == null) {
                                        navController.navigate("Login screen")
                                    } else {
                                        openEditProfile()
                                    }
                                }
                        ) {
                            Text(
                                text = if (activeUser == null) "Masuk / Daftar" else "Edit Profil",
                                color = if (activeUser == null) Color.White else HimeEveAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                            )
                        }
                    }

                // 3-Mini-Card Quick Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileQuickStatCard(
                        count = state.watchHistory.size,
                        label = "Ditonton",
                        onClick = { showFullHistorySheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    ProfileQuickStatCard(
                        count = state.watchlistMovies.size,
                        label = "Koleksi",
                        onClick = {
                            navController.navigate("Watchlist screen") { launchSingleTop = true }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ProfileQuickStatCard(
                        count = downloadsList.size,
                        label = "Unduhan",
                        onClick = { navController.navigate("Downloads screen") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            }
        }

        // Section: Strip Riwayat Tontonan
        ProfileSectionTitle("Riwayat Tontonan")
        ProfileGroupCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFullHistorySheet = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = RoundedCornerShape(9.dp),
                        color = HimeEveAccentSoft
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Lanjutkan Menonton",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = HimeEveInk,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Lihat Semua",
                        color = HimeEveAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Lihat semua riwayat",
                        tint = HimeEveAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (state.watchHistory.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(HimeEveSurfaceSoft)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = R.drawable.mascot_fox_sleeping),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(54.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Belum ada riwayat tontonan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HimeEveInk
                            )
                            Text(
                                "Episode atau film yang kamu putar otomatis tersimpan di sini.",
                                fontSize = 11.sp,
                                color = HimeEveMuted
                            )
                        }
                        Surface(
                            color = HimeEveAccent,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .bounceClick(pressedScale = 0.94f) {
                                    navController.navigate("Home screen") { launchSingleTop = true }
                                }
                        ) {
                            Text(
                                "Mulai Nonton",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.watchHistory.take(15), key = { it.key }) { entry ->
                            WatchHistoryThumbnailCard(
                                entry = entry,
                                onClick = {
                                    val t = Uri.encode(entry.title)
                                    val p = Uri.encode(entry.posterUrl.ifBlank { entry.coverUrl })
                                    navController.navigate("Details screen/${entry.type}/${entry.id}?title=$t&poster=$p&autoPlay=true")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Section: Quick Utility Grid (4 Kartu Tonal Modern — Zero Duplikat)
        ProfileSectionTitle("Utilitas Cepat")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickUtilityTile(
                    icon = Icons.Rounded.Download,
                    iconBg = Color(0xFFEFF6FF),
                    iconTint = Color(0xFF2563EB),
                    title = "Unduhan Saya",
                    subtitle = if (downloadsList.isEmpty()) "0 file offline" else "${downloadsList.size} ep · ${HimeEvePreferences.formatCacheMb(downloadsTotalBytes)}",
                    onClick = { navController.navigate("Downloads screen") },
                    modifier = Modifier.weight(1f)
                )
                QuickUtilityTile(
                    icon = Icons.Rounded.Storefront,
                    iconBg = HimeEveAccentSoft,
                    iconTint = HimeEveAccent,
                    title = "Toko Border",
                    subtitle = "$crystalNdBalance Crystal ND",
                    onClick = { showBorderShopDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickUtilityTile(
                    icon = Icons.Rounded.CalendarMonth,
                    iconBg = Color(0xFFFEF3C7),
                    iconTint = Color(0xFFD97706),
                    title = "Jadwal Rilis",
                    subtitle = if (releaseScheduleMovies.isEmpty()) "Lihat rilis terbaru" else "${releaseScheduleMovies.size} judul terbaru",
                    onClick = { showReleaseScheduleSheet = true },
                    modifier = Modifier.weight(1f)
                )
                QuickUtilityTile(
                    icon = Icons.Rounded.BarChart,
                    iconBg = Color(0xFFECFDF5),
                    iconTint = Color(0xFF059669),
                    title = "Statistik Nonton",
                    subtitle = "${state.watchHistory.size} judul ditonton",
                    onClick = { showWatchStatsSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section: Pengaturan & Layanan
        ProfileSectionTitle("Pengaturan & Layanan")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.Settings,
                iconBg = Color(0xFFFFF6EE),
                accentTint = HimeEveAccent,
                title = "Pengaturan Aplikasi",
                subtitle = "Kualitas: ${settings.defaultVideoQuality} • Auto-Next ${if (settings.autoNextEpisode) "Aktif" else "Nonaktif"}",
                onClick = { navController.navigate("Settings screen") }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.NotificationsActive,
                iconBg = Color(0xFFFEF3C7),
                accentTint = Color(0xFFD97706),
                title = "Pengingat Episode",
                subtitle = "Notifikasi: ${if (settings.newReleaseNotifEnabled) "Aktif" else "Nonaktif"} · ${settings.subtitleSize} subtitle",
                onClick = { navController.navigate("Reminders screen") }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.BugReport,
                iconBg = Color(0xFFF3E8FF),
                accentTint = Color(0xFF7C3AED),
                title = "Bantuan & Laporkan Masalah",
                subtitle = "Kendala stream, subtitle, atau saran fitur",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/flowzyren-wq/HimeEve/issues/new")))
                    }.onFailure {
                        Toast.makeText(context, "Tidak bisa membuka browser.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.SystemUpdate,
                iconBg = Color(0xFFE0F2FE),
                accentTint = Color(0xFF0284C7),
                title = "Cek Pembaruan & Tentang HimeEve",
                subtitle = if (isCheckingUpdate) "Memeriksa rilis terbaru..." else "Versi v$versionName · Ketuk untuk cek update",
                onClick = {
                    if (!isCheckingUpdate) {
                        isCheckingUpdate = true
                        scope.launch {
                            val latest = AppUpdateChecker.checkLatest(versionName)
                            updateResultInfo = latest
                            isCheckingUpdate = false
                            showUpdateDialog = true
                        }
                    }
                }
            )
        }

        // Section: Komunitas
        ProfileSectionTitle("Komunitas")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.MusicNote,
                iconBg = Color(0xFFFFF6EE),
                accentTint = HimeEveAccent,
                title = "TikTok · @ngotakfc3",
                subtitle = "Update & info komunitas NgotakFC",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/@ngotakfc3")))
                    }.onFailure {
                        Toast.makeText(context, "Tidak bisa membuka TikTok.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.Info,
                iconBg = Color(0xFFFDF2F8),
                accentTint = Color(0xFFDB2777),
                title = "Instagram · @ngotakfc",
                subtitle = "Profil Instagram komunitas NgotakFC",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/ngotakfc/")))
                    }.onFailure {
                        Toast.makeText(context, "Tidak bisa membuka Instagram.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        if (user != null) {
            OutlinedButton(
                onClick = {
                    FirebaseAuthRepository.signOut(context)
                    Toast.makeText(context, "Berhasil keluar", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HimeEveCrimson.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFFFF5F5),
                    contentColor = HimeEveCrimson
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }

    if (showFullHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFullHistorySheet = false },
            sheetState = sheetState,
            containerColor = HimeEveSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Semua Riwayat Tontonan", color = HimeEveInk, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${state.watchHistory.size} judul tercatat", color = HimeEveMuted, fontSize = 12.sp)
                    }
                    if (state.watchHistory.isNotEmpty()) {
                        TextButton(onClick = {
                            movieViewModel.clearWatchHistory(context)
                            Toast.makeText(context, "Riwayat dihapus", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Hapus Semua", color = HimeEveCrimson, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (state.watchHistory.isEmpty()) {
                    Text("Belum ada riwayat tontonan.", color = HimeEveMuted, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.watchHistory, key = { it.key }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = HimeEveSurfaceSoft,
                                border = BorderStroke(0.5.dp, HimeEveLine),
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .bounceClick(pressedScale = 0.97f) {
                                        showFullHistorySheet = false
                                        val t = Uri.encode(entry.title)
                                        val p = Uri.encode(entry.posterUrl.ifBlank { entry.coverUrl })
                                        navController.navigate("Details screen/${entry.type}/${entry.id}?title=$t&poster=$p&autoPlay=true")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HimeEvePoster(
                                        title = entry.title,
                                        posterUrl = entry.coverUrl.ifBlank { entry.posterUrl },
                                        category = entry.category,
                                        type = entry.type,
                                        modifier = Modifier.size(width = 84.dp, height = 50.dp).clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(entry.title, color = HimeEveInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${entry.compactBadgeLabel} · ${formatRelativeTime(entry.updatedAtMs)}", color = HimeEveMuted, fontSize = 11.sp)
                                    }
                                    IconButton(onClick = { movieViewModel.removeWatchHistoryEntry(context, entry.id, entry.type) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = HimeEveMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUpdateDialog) {
        val info = updateResultInfo
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = {
                Text(
                    text = when {
                        info == null -> "Cek Pembaruan"
                        info.isNewer -> "Pembaruan Tersedia (v${info.latestTag})"
                        else -> "HimeEve Sudah Terbaru"
                    },
                    color = HimeEveInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val msg = when {
                    info == null -> "Versi saat ini: v$versionName.\nTidak dapat terhubung ke server rilis GitHub saat ini. Kamu tetap dapat membuka halaman rilis secara manual."
                    info.isNewer -> "Versi baru v${info.latestTag} tersedia (saat ini v$versionName).\n\n${info.notes.take(260)}"
                    else -> "Kamu sudah memakai versi terbaru v$versionName."
                }
                Text(msg, color = HimeEveMuted, fontSize = 13.sp)
            },
            confirmButton = {
                val targetUrl = info?.apkDownloadUrl?.ifBlank { info.releaseUrl }
                    ?: info?.releaseUrl?.ifBlank { "https://github.com/flowzyren-wq/HimeEve/releases/latest" }
                    ?: "https://github.com/flowzyren-wq/HimeEve/releases/latest"
                Button(
                    onClick = {
                        showUpdateDialog = false
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent)
                ) {
                    Text(if (info?.isNewer == true) "Unduh Update" else "Buka Halaman Rilis", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text("Tutup", color = HimeEveMuted)
                }
            },
            containerColor = HimeEveSurface
        )
    }

    connectionsDialogTitle?.let { dlgTitle ->
        AlertDialog(
            onDismissRequest = { connectionsDialogTitle = null },
            title = { Text(dlgTitle, color = HimeEveInk) },
            text = {
                if (connectionsList.isEmpty()) {
                    Text("Belum ada daftar $dlgTitle.", color = HimeEveMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        connectionsList.forEach { person ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(32.dp).clip(CircleShape).background(HimeEveAccent), contentAlignment = Alignment.Center) {
                                    Text(person.displayName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Column {
                                    Text(person.displayName, color = HimeEveInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(person.username, color = HimeEveMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { connectionsDialogTitle = null }) { Text("Tutup", color = HimeEveAccent) } },
            containerColor = HimeEveSurface
        )
    }

    if (showEditProfileSheet) {
        val currentUser = user
        val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!isSavingProfile) showEditProfileSheet = false },
            sheetState = editSheetState,
            containerColor = HimeEveSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "Edit Profil",
                            color = HimeEveInk,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentUser?.let { "Akun: ${it.identifier}" } ?: "Tersimpan di perangkat",
                            color = HimeEveMuted,
                            fontSize = 12.sp
                        )
                    }
                    if (currentUser != null) {
                        TextButton(
                            enabled = !isSavingProfile,
                            onClick = {
                                FirebaseAuthRepository.signOut(context)
                                showEditProfileSheet = false
                                Toast.makeText(context, "Berhasil keluar", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("Keluar", color = HimeEveCrimson, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Live Banner Preview + Gallery Picker + Reset Default
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Banner Profil",
                        color = HimeEveInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    val editedBannerFile = remember(editedBannerPath) {
                        editedBannerPath
                            .takeIf { it.isNotBlank() }
                            ?.let(::File)
                            ?.takeIf { it.exists() && it.length() > 0L }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, HimeEveLine, RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFFE4CA),
                                        Color(0xFFFFCEAA),
                                        Color(0xFFFFF1E3)
                                    )
                                )
                            )
                    ) {
                        if (editedBannerFile != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(editedBannerFile)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Pratinjau Banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "Banner Default Hangat",
                                color = HimeEveInk.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = !isSavingProfile,
                            onClick = {
                                pickBannerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, HimeEveAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("edit_profile_banner_button")
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = HimeEveAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Ubah Banner", color = HimeEveAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (editedBannerPath.isNotBlank()) {
                            TextButton(
                                enabled = !isSavingProfile,
                                onClick = { editedBannerPath = "" },
                                modifier = Modifier.testTag("edit_profile_banner_reset_button")
                            ) {
                                Text("Reset ke Default", color = HimeEveMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Live Avatar Preview + Gallery Picker
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HimeEveUserAvatar(
                        displayName = editedDisplayName.ifBlank { "HimeEve" },
                        avatarType = editedAvatarType,
                        avatarValue = editedAvatarValue,
                        size = 80.dp,
                        ringColor = Color(0xFFFE6F01),
                        isGuest = currentUser == null && editedAvatarType == "none"
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = !isSavingProfile,
                            onClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, HimeEveAccent.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = HimeEveAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih dari Galeri", color = HimeEveAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (editedAvatarType != "none") {
                            TextButton(
                                enabled = !isSavingProfile,
                                onClick = {
                                    editedAvatarType = "none"
                                    editedAvatarValue = ""
                                }
                            ) {
                                Text("Reset", color = HimeEveMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Built-in Anime Preset Avatars (1-tap select)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Avatar Karakter",
                        color = HimeEveInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(HimeEvePresetAvatars, key = { it.id }) { preset ->
                            val isSelected = editedAvatarType == "preset" && editedAvatarValue == preset.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .testTag("preset_avatar_${preset.id}")
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isSavingProfile) {
                                        editedAvatarType = "preset"
                                        editedAvatarValue = preset.id
                                    }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(2.5.dp, Color(0xFFFE6F01), CircleShape).padding(3.dp)
                                            } else {
                                                Modifier.border(1.dp, HimeEveLine, CircleShape).padding(2.dp)
                                            }
                                        )
                                        .clip(CircleShape)
                                ) {
                                    HimeEvePresetAvatarArtwork(preset = preset, fontSizeSp = 19f)
                                }
                                Text(
                                    text = preset.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) HimeEveAccent else HimeEveMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Display Name (non-empty validation)
                val isNameBlank = editedDisplayName.trim().isEmpty()
                OutlinedTextField(
                    value = editedDisplayName,
                    onValueChange = { if (it.length <= 40) editedDisplayName = it },
                    label = { Text("Nama Tampilan") },
                    singleLine = true,
                    isError = isNameBlank,
                    supportingText = {
                        if (isNameBlank) {
                            Text("Nama tampilan tidak boleh kosong", color = HimeEveCrimson, fontSize = 11.sp)
                        }
                    },
                    enabled = !isSavingProfile,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                )

                // Short Bio (max 120 chars)
                OutlinedTextField(
                    value = editedBio,
                    onValueChange = { if (it.length <= 120) editedBio = it },
                    label = { Text("Bio Singkat") },
                    placeholder = { Text("Tulis bio singkat (opsional)", color = HimeEveMuted) },
                    maxLines = 3,
                    supportingText = {
                        Text("${editedBio.length}/120", color = HimeEveMuted, fontSize = 11.sp)
                    },
                    enabled = !isSavingProfile,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio_input")
                )
            }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = !isSavingProfile,
                        onClick = { showEditProfileSheet = false }
                    ) {
                        Text("Batal", color = HimeEveMuted)
                    }
                    Button(
                        enabled = !isSavingProfile && editedDisplayName.trim().isNotEmpty(),
                        onClick = {
                            isSavingProfile = true
                            scope.launch {
                                try {
                                    HimeEvePreferences.setProfileInfo(
                                        context = context,
                                        displayName = editedDisplayName,
                                        bio = editedBio,
                                        avatarType = editedAvatarType,
                                        avatarValue = editedAvatarValue
                                    )
                                    HimeEvePreferences.setProfileBannerPath(
                                        context = context,
                                        bannerPath = editedBannerPath
                                    )
                                    if (editedAvatarType == "none") {
                                        ProfileAvatarStorage.clearAvatarFile(context)
                                    }
                                    if (editedBannerPath.isBlank()) {
                                        ProfileAvatarStorage.clearBannerFile(context)
                                    }
                                    if (currentUser != null) {
                                        FirebaseAuthRepository.updateDisplayName(context, editedDisplayName)
                                            .onSuccess { updated ->
                                                FirestoreSyncRepository.upsertUserProfile(context.applicationContext, updated)
                                                profileSummary = SocialRepository.loadProfileSummary(context.applicationContext, updated)
                                            }
                                    }
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                                        showEditProfileSheet = false
                                        runCatching {
                                            Toast.makeText(context, "Profil diperbarui", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } finally {
                                    isSavingProfile = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("edit_profile_save_button")
                    ) {
                        Text(if (isSavingProfile) "Menyimpan..." else "Simpan", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Toko Border — Discord Shop x LokLok Light Mode (90% neutral, 10% #FE6F01 accent, 60fps AnimatedAvatarBorder)
    if (showBorderShopDialog) {
        val haptic = LocalHapticFeedback.current
        val shopSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var selectedShopFilter by remember { mutableStateOf("Semua") }
        var showCoinRulesSheet by remember { mutableStateOf(false) }
        val shopFilters = remember { listOf("Semua", "Rare", "Epic", "Legend", "Dimiliki") }
        val shopItems = remember { com.himeeve.app.ui.components.AvatarBorderCatalog.ALL }
        var selectedBorderId by remember {
            mutableStateOf(settings.equippedAvatarBorderId.ifBlank { shopItems.first().id })
        }
        val selectedItem = shopItems.firstOrNull { it.id == selectedBorderId } ?: shopItems.first()
        val filteredShopItems = remember(selectedShopFilter, settings.ownedAvatarBorders, shopItems) {
            when (selectedShopFilter) {
                "Dimiliki" -> shopItems.filter { it.id in settings.ownedAvatarBorders }
                "Semua" -> shopItems
                else -> shopItems.filter { it.rarity.label.equals(selectedShopFilter, ignoreCase = true) }
            }
        }
        val bannerPath = settings.profileBannerPath.takeIf { it.isNotBlank() && java.io.File(it).exists() }
        val previewName = settings.profileDisplayName.ifBlank {
            user?.let { profileSummary?.displayName ?: it.displayName } ?: "Mode Tamu"
        }
        val previewHandle = user?.identifier
            ?.substringBefore("@")
            ?.takeIf { it.isNotBlank() }
            ?.let { "@$it" }
            ?: "${state.watchHistory.size} Ditonton • ${state.watchlistMovies.size} Koleksi"
        val isSelectedOwned = selectedItem.id in settings.ownedAvatarBorders
        val isSelectedEquipped = settings.equippedAvatarBorderId == selectedItem.id
        val canAffordSelected = crystalNdBalance >= selectedItem.price

        ModalBottomSheet(
            onDismissRequest = { showBorderShopDialog = false },
            sheetState = shopSheetState,
            containerColor = Color(0xFFF6F7F9),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header + Crystal ND Balance Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Toko Border",
                            color = Color(0xFF14161B),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Frame PFP animasi 60fps",
                            color = Color(0xFF6B7280),
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showCoinRulesSheet = true
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE8EBF0)),
                        modifier = Modifier.testTag("shop_crystal_balance_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.ic_crystal_nd),
                                contentDescription = "Crystal ND",
                                modifier = Modifier.size(20.dp)
                            )
                            NumberFlowCounter(
                                count = crystalNdBalance,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFE6F01),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text("Crystal ND", color = Color(0xFF14161B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Live Interactive Banner + PFP Showcase Card (Dark-Slate Banner, Neutral #FFFFFF Surface)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE8EBF0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(94.dp)
                        ) {
                            if (bannerPath != null) {
                                AsyncImage(
                                    model = java.io.File(bannerPath),
                                    contentDescription = "Banner Preview Toko",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF1A202C), Color(0xFF283142), Color(0xFF334155))
                                            )
                                        )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f)),
                                            startY = 30f
                                        )
                                    )
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.94f),
                                border = BorderStroke(0.5.dp, Color(0xFFE8EBF0)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    if (isSelectedEquipped) "Sedang Dipakai" else "Mode Pratinjau",
                                    color = if (isSelectedEquipped) Color(0xFF128056) else Color(0xFF14161B),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HimeEveUserAvatar(
                                displayName = previewName,
                                avatarType = settings.profileAvatarType,
                                avatarValue = settings.profileAvatarValue,
                                size = 84.dp,
                                showRing = false,
                                borderSpec = selectedItem,
                                isBorderAnimated = true,
                                isGuest = user == null
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    previewName,
                                    color = Color(0xFF14161B),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    previewHandle,
                                    color = Color(0xFF6B7280),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(selectedItem.rarity.dotColor)
                                    )
                                    Text(
                                        "${selectedItem.name} • ${selectedItem.rarity.label.uppercase()}",
                                        color = Color(0xFF14161B),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (settings.equippedAvatarBorderId.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { HimeEvePreferences.equipAvatarBorder(context, null) }
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE8EBF0)),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Lepas", fontSize = 11.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Selected item action bar
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                selectedItem.motionLabel,
                                color = Color(0xFF6B7280),
                                fontSize = 11.sp
                            )
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        if (isSelectedOwned) {
                                            HimeEvePreferences.equipAvatarBorder(context, selectedItem.id)
                                            Toast.makeText(context, "${selectedItem.name} dipasang", Toast.LENGTH_SHORT).show()
                                        } else if (canAffordSelected) {
                                            HimeEvePreferences.purchaseAvatarBorder(context, selectedItem.id, selectedItem.price)
                                            Toast.makeText(context, "${selectedItem.name} dibeli dan dipasang", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Butuh ${selectedItem.price - crystalNdBalance} Crystal ND lagi",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                enabled = !isSelectedEquipped && (isSelectedOwned || canAffordSelected),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelectedOwned) Color(0xFF14161B) else Color(0xFFFE6F01),
                                    disabledContainerColor = Color(0xFFF1F3F6)
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                val ctaLabel = when {
                                    isSelectedEquipped -> "Sedang Dipakai"
                                    isSelectedOwned -> "Pasang Border"
                                    canAffordSelected -> "Beli dengan ${selectedItem.price} Crystal ND"
                                    else -> "Butuh ${selectedItem.price - crystalNdBalance} Crystal ND Lagi"
                                }
                                Text(
                                    ctaLabel,
                                    color = if (!isSelectedEquipped && (isSelectedOwned || canAffordSelected)) Color.White else Color(0xFF6B7280),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Rarity & Ownership Filter Tabs with Sliding Pill Indicator (Spring.DampingRatioLowBouncy)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE8EBF0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        val tabWidth = maxWidth / shopFilters.size
                        val selectedIndex = shopFilters.indexOf(selectedShopFilter).coerceAtLeast(0)
                        val indicatorOffset by androidx.compose.animation.core.animateDpAsState(
                            targetValue = tabWidth * selectedIndex,
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                            ),
                            label = "shop_filter_pill"
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(tabWidth)
                                .height(34.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFE6F01))
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            shopFilters.forEach { label ->
                                val active = label == selectedShopFilter
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedShopFilter = label
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        color = if (active) Color.White else Color(0xFF6B7280),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // 2-Column Clean #FFFFFF Cosmetic Grid with #F3F5F8 Stage
                if (filteredShopItems.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE8EBF0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = Color(0xFF6B7280), modifier = Modifier.size(28.dp))
                            Text("Belum ada border di filter ini", color = Color(0xFF14161B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Kumpulkan Crystal ND dari menonton, pengikut, komentar, dan like.", color = Color(0xFF6B7280), fontSize = 11.sp)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredShopItems.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { item ->
                                    val isSelected = item.id == selectedItem.id
                                    val isOwned = item.id in settings.ownedAvatarBorders
                                    val isEquipped = settings.equippedAvatarBorderId == item.id
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedBorderId = item.id
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color(0xFFFE6F01) else Color(0xFFE8EBF0)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Stage pratinjau #F3F5F8
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFFF3F5F8))
                                            ) {
                                                // Minimalist rarity dot + label
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(item.rarity.dotColor)
                                                    )
                                                    Text(
                                                        item.rarity.label.uppercase(),
                                                        color = Color(0xFF6B7280),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                // 60fps vector badge
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Star,
                                                        contentDescription = null,
                                                        tint = Color(0xFF6B7280),
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Text("60fps", color = Color(0xFF6B7280), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }

                                                // Live 60fps mini preview
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .padding(top = 12.dp)
                                                ) {
                                                    HimeEveUserAvatar(
                                                        displayName = previewName,
                                                        avatarType = settings.profileAvatarType,
                                                        avatarValue = settings.profileAvatarValue,
                                                        size = 76.dp,
                                                        showRing = false,
                                                        borderSpec = item,
                                                        isBorderAnimated = true,
                                                        isGuest = user == null
                                                    )
                                                }
                                            }

                                            Text(
                                                item.name,
                                                color = Color(0xFF14161B),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 2.dp)
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFFF1F3F6),
                                                modifier = Modifier.padding(horizontal = 2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (!isOwned) {
                                                        androidx.compose.foundation.Image(
                                                            painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.ic_crystal_nd),
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        when {
                                                            isEquipped -> "Dipakai"
                                                            isOwned -> "Dimiliki"
                                                            else -> "${item.price}"
                                                        },
                                                        color = when {
                                                            isEquipped -> Color(0xFF128056)
                                                            isOwned -> Color(0xFF14161B)
                                                            else -> Color(0xFFFE6F01)
                                                        },
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Sheet Rincian 4 Sumber Resmi Crystal ND
        if (showCoinRulesSheet) {
            val rulesSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showCoinRulesSheet = false },
                sheetState = rulesSheetState,
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.ic_crystal_nd),
                            contentDescription = "Crystal ND",
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                "Cara Mendapatkan Crystal ND",
                                color = Color(0xFF14161B),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "Saldo saat ini: $crystalNdBalance Crystal ND",
                                color = Color(0xFF6B7280),
                                fontSize = 12.sp
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE8EBF0))
                    val sources = listOf(
                        Triple("Menonton episode / film selesai", "Otomatis saat progres >= 90%", "+10 Crystal ND"),
                        Triple("Mendapatkan Pengikut baru", "Setiap user baru mengikuti profilmu", "+15 Crystal ND"),
                        Triple("Menulis komentar baru", "1x per judul untuk mencegah spam", "+5 Crystal ND"),
                        Triple("Komentar mendapat Like", "Setiap like dari pengguna lain", "+2 Crystal ND")
                    )
                    sources.forEach { (title, desc, reward) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF6F7F9),
                            border = BorderStroke(1.dp, Color(0xFFE8EBF0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(title, color = Color(0xFF14161B), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(desc, color = Color(0xFF6B7280), fontSize = 11.sp)
                                }
                                Text(reward, color = Color(0xFFFE6F01), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Jadwal Rilis — real in-app ModalBottomSheet grouped by day from latestReleases / movies
    if (showReleaseScheduleSheet) {
        val scheduleSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dayLabels = remember {
            listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
        }
        val groupedReleases = remember(releaseScheduleMovies) {
            releaseScheduleMovies
                .groupBy { movie ->
                    val raw = movie.releaseDate.trim()
                    val matchedDay = dayLabels.firstOrNull { raw.contains(it, ignoreCase = true) }
                    matchedDay ?: dayLabels[kotlin.math.abs(movie.id) % dayLabels.size]
                }
                .entries
                .sortedBy { dayLabels.indexOf(it.key).let { idx -> if (idx < 0) 99 else idx } }
        }
        ModalBottomSheet(
            onDismissRequest = { showReleaseScheduleSheet = false },
            sheetState = scheduleSheetState,
            containerColor = HimeEveSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Jadwal Rilis",
                        color = HimeEveInk,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (releaseScheduleMovies.isEmpty()) "Belum ada data rilis terbaru saat ini."
                        else "${releaseScheduleMovies.size} rilisan terbaru dikelompokkan per hari",
                        color = HimeEveMuted,
                        fontSize = 12.sp
                    )
                }

                if (groupedReleases.isEmpty()) {
                    Text(
                        "Rilis terbaru akan muncul otomatis setelah katalog dimuat dari Beranda.",
                        color = HimeEveMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 460.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(groupedReleases, key = { it.key }) { (day, moviesForDay) ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = HimeEveAccentSoft
                                ) {
                                    Text(
                                        text = "$day · ${moviesForDay.size} judul",
                                        color = HimeEveAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                moviesForDay.forEach { movie: Movie ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = HimeEveSurfaceSoft,
                                        border = BorderStroke(0.5.dp, HimeEveLine),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bounceClick(pressedScale = 0.97f) {
                                                showReleaseScheduleSheet = false
                                                val t = Uri.encode(movie.title)
                                                val p = Uri.encode(movie.image.ifBlank { movie.cover })
                                                navController.navigate("Details screen/${movie.type}/${movie.id}?title=$t&poster=$p")
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            HimeEvePoster(
                                                title = movie.title,
                                                posterUrl = movie.image.ifBlank { movie.cover },
                                                category = movie.genres.firstOrNull()?.title ?: "",
                                                type = movie.type,
                                                modifier = Modifier
                                                    .size(width = 48.dp, height = 64.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    movie.title,
                                                    color = HimeEveInk,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val meta = listOfNotNull(
                                                    movie.genres.firstOrNull()?.title?.takeIf { it.isNotBlank() },
                                                    movie.year.takeIf { it > 0 }?.toString(),
                                                    movie.releaseDate.takeIf { it.isNotBlank() }
                                                ).joinToString(" · ")
                                                Text(
                                                    meta.ifBlank { "Rilis terbaru" },
                                                    color = HimeEveMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = HimeEveMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Statistik Nonton — real in-app ModalBottomSheet with totals, category breakdown & achievements
    if (showWatchStatsSheet) {
        val statsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val totalWatched = state.watchHistory.size
        val completedCount = remember(state.watchHistory) {
            state.watchHistory.count { it.progressFraction >= 0.9f }
        }
        val categoryBreakdown = remember(state.watchHistory) {
            state.watchHistory
                .groupingBy { entry ->
                    entry.category.trim().replaceFirstChar { it.uppercase() }.ifBlank { "Lainnya" }
                }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
        }
        val achievements = remember(totalWatched, completedCount, state.watchlistMovies.size) {
            listOf(
                Triple("Penonton Pertama", "Tonton 1 judul", totalWatched >= 1),
                Triple("Maraton Akhir Pekan", "Tonton 5 judul", totalWatched >= 5),
                Triple("Penjelajah Katalog", "Tonton 15 judul", totalWatched >= 15),
                Triple("Kolektor Sejati", "Simpan 5 koleksi", state.watchlistMovies.size >= 5),
                Triple("Penamat Handal", "Selesaikan 3 judul", completedCount >= 3)
            )
        }
        ModalBottomSheet(
            onDismissRequest = { showWatchStatsSheet = false },
            sheetState = statsSheetState,
            containerColor = HimeEveSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Statistik Nonton",
                        color = HimeEveInk,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Ringkasan aktivitas menonton kamu di HimeEve",
                        color = HimeEveMuted,
                        fontSize = 12.sp
                    )
                }

                // Summary Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = HimeEveAccentSoft,
                        border = BorderStroke(1.dp, Color(0xFFFFD8B8))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            NumberFlowCounter(
                                count = totalWatched,
                                style = MaterialTheme.typography.headlineSmall,
                                color = HimeEveAccent,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text("Total Ditonton", color = HimeEveMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            NumberFlowCounter(
                                count = completedCount,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFF059669),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text("Selesai Ditonton", color = HimeEveMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // Favorite Genre / Category Breakdown
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Kategori Favorit",
                        color = HimeEveInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (categoryBreakdown.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = HimeEveSurfaceSoft
                        ) {
                            Text(
                                "Belum ada data tontonan. Mulai tonton judul favoritmu untuk melihat statistik kategori.",
                                color = HimeEveMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        val maxCount = categoryBreakdown.first().value.coerceAtLeast(1)
                        categoryBreakdown.forEach { (category, count) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(category, color = HimeEveInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("$count judul", color = HimeEveMuted, fontSize = 12.sp)
                                }
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / maxCount.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = HimeEveAccent,
                                    trackColor = HimeEveLine.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }

                // Watch Achievements
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pencapaian Menonton",
                        color = HimeEveInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    achievements.forEach { (title, desc, unlocked) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (unlocked) Color(0xFFFFF7ED) else HimeEveSurfaceSoft,
                            border = BorderStroke(
                                1.dp,
                                if (unlocked) Color(0xFFFFD8B8) else HimeEveLine.copy(alpha = 0.7f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(34.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (unlocked) HimeEveAccentSoft else HimeEveLine.copy(alpha = 0.45f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = if (unlocked) HimeEveAccent else HimeEveMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        title,
                                        color = if (unlocked) HimeEveInk else HimeEveMuted,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(desc, color = HimeEveMuted, fontSize = 11.sp)
                                }
                                Text(
                                    if (unlocked) "Tercapai" else "Terkunci",
                                    color = if (unlocked) HimeEveAccent else HimeEveMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Native NumberFlow-style counter using per-digit AnimatedContent rolling transitions.
 */
@Composable
private fun NumberFlowCounter(
    count: Int,
    style: TextStyle,
    color: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    val digits = count.coerceAtLeast(0).toString()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        digits.forEachIndexed { index, char ->
            val placeKey = digits.length - index
            key(placeKey) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val movingUp = targetState >= initialState
                        val enter = slideInVertically(tween(220)) { h -> if (movingUp) h else -h } + fadeIn(tween(180))
                        val exit = slideOutVertically(tween(220)) { h -> if (movingUp) -h else h } + fadeOut(tween(160))
                        enter.togetherWith(exit)
                    },
                    label = "number-flow-digit-$placeKey"
                ) { digit ->
                    Text(
                        text = digit.toString(),
                        style = style,
                        color = color,
                        fontWeight = fontWeight,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileQuickStatCard(
    count: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .bounceClick(pressedScale = 0.94f, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(0.5.dp, Color(0xFFFFE2C8))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            NumberFlowCounter(
                count = count,
                style = MaterialTheme.typography.titleMedium,
                color = HimeEveInk,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = HimeEveMuted,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun QuickUtilityTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    showAlertDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .bounceClick(pressedScale = 0.95f, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = HimeEveSurface,
        border = BorderStroke(0.5.dp, HimeEveLine.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = RoundedCornerShape(11.dp),
                    color = iconBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                }
                if (showAlertDot) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(HimeEveCrimson)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = HimeEveInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = HimeEveMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Rich LokLok-style Watch History card:
 * 16:9 landscape card (160.dp, RoundedCornerShape(14.dp)) with episode badge,
 * remaining duration/percent label, animated #FE6F01 progress bar, and 1-line title.
 */
@Composable
fun WatchHistoryThumbnailCard(
    entry: WatchHistoryEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = entry.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "watch-history-progress"
    )
    val remainingText = remember(entry.durationMs, entry.positionMs, entry.progressFraction) {
        when {
            entry.durationMs > 0L && entry.positionMs > 0L -> {
                val remMin = ((entry.durationMs - entry.positionMs).coerceAtLeast(0L) / 60_000L).toInt()
                if (remMin > 0) "-${remMin}m" else "${(entry.progressFraction * 100).toInt()}%"
            }
            else -> ""
        }
    }

    Column(
        modifier = modifier
            .width(160.dp)
            .bounceClick(pressedScale = 0.95f, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(HimeEveSurfaceSoft)
                .border(0.5.dp, HimeEveLine.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
        ) {
            HimeEvePoster(
                title = entry.title,
                posterUrl = entry.coverUrl.ifBlank { entry.posterUrl },
                category = entry.category,
                type = entry.type,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                isBackdrop = true
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.82f)
                        )
                    )
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp),
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.62f)
            ) {
                Text(
                    text = entry.compactBadgeLabel,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = HimeEveAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Lanjut",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (remainingText.isNotBlank()) {
                    Text(
                        text = remainingText,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            if (entry.progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp),
                    color = HimeEveAccent,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
        }
        Text(
            text = entry.title,
            color = HimeEveInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun ProfileSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = HimeEveMuted,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun ProfileGroupCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = HimeEveSurface,
        border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.7f))
    ) {
        Column { content() }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconBg: Color = HimeEveAccentSoft,
    accentTint: Color = HimeEveAccent,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(11.dp),
            color = iconBg
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accentTint, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.sp, color = HimeEveMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = HimeEveMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

