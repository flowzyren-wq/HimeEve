package com.himeeve.app.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.himeeve.app.R
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.data.FirestoreSyncRepository
import com.himeeve.app.data.SocialProfileSummary
import com.himeeve.app.data.SocialRepository
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.models.DownloadItem
import com.himeeve.app.repository.HomeCatalogDiskCache
import com.himeeve.app.ui.components.AnimatedCounterText
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.HimeEvePoster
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
import com.himeeve.app.utils.PosterArtworkResolver
import com.himeeve.app.utils.WatchHistoryEntry
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * LokLok-grade Profile ("Saya") hub in 100% Light Theme Material 3 Expressive.
 *
 * Includes:
 * 1. Expressive Profile Header Card (warm gradient, orange ring avatar, status badge, Edit/Masuk CTA, 3-mini-card Quick Stats)
 * 2. Rich 16:9 Watch History Carousel with animated orange progress bar + remaining time
 * 3. 2x2 Quick Utility Grid (Unduhan Saya, Notifikasi & Rilisan, Preferensi Player, Bersihkan Cache real MB)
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
    var cacheBytes by remember {
        mutableLongStateOf(runCatching { HimeEvePreferences.computeAppCacheBytes(context) }.getOrDefault(0L))
    }
    var showFullHistorySheet by remember { mutableStateOf(false) }
    var connectionsDialogTitle by remember { mutableStateOf<String?>(null) }
    var connectionsList by remember { mutableStateOf<List<SocialProfileSummary>>(emptyList()) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var editedDisplayName by remember { mutableStateOf("") }
    var isSavingProfile by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResultInfo by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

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
            cacheBytes = runCatching { HimeEvePreferences.computeAppCacheBytes(context) }.getOrDefault(0L)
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

        // Expressive Profile Header Card + Quick Stats
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFFFFE2C8)),
            color = HimeEveSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFF5EB), Color.White)
                        )
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val activeUser = user
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .border(2.dp, HimeEveAccent, CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(if (activeUser == null) HimeEveSurface else HimeEveAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeUser == null) {
                            AsyncImage(
                                model = R.drawable.mascot_hime_splash,
                                contentDescription = "Avatar Tamu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Text(
                                (profileSummary?.displayName ?: activeUser.displayName).take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeUser?.let { profileSummary?.displayName ?: it.displayName } ?: "Mode Tamu",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = HimeEveInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (activeUser != null) HimeEveAccentSoft else Color(0xFFEEF1F5),
                                border = BorderStroke(
                                    0.5.dp,
                                    if (activeUser != null) Color(0xFFFFD4B0) else HimeEveLine
                                )
                            ) {
                                Text(
                                    text = if (activeUser != null) "Member HimeEve" else "Tamu",
                                    color = if (activeUser != null) HimeEveAccent else HimeEveMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (activeUser == null) {
                            Text(
                                "Masuk untuk sinkronisasi riwayat & koleksi",
                                fontSize = 12.sp,
                                color = HimeEveMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${profileSummary?.followingCount ?: 0} Telah Mengikuti",
                                    fontSize = 12.sp,
                                    color = HimeEveMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            connectionsList = SocialRepository.listConnections(context, fansMode = false)
                                            connectionsDialogTitle = "Telah Mengikuti"
                                        }
                                    }
                                )
                                Text("·", fontSize = 12.sp, color = HimeEveMuted)
                                Text(
                                    "${profileSummary?.fansCount ?: 0} Fans",
                                    fontSize = 12.sp,
                                    color = HimeEveMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            connectionsList = SocialRepository.listConnections(context, fansMode = true)
                                            connectionsDialogTitle = "Fans"
                                        }
                                    }
                                )
                            }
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
                                    editedDisplayName = profileSummary?.displayName ?: activeUser.displayName
                                    showAccountDialog = true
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

        // Section: Quick Utility Grid (4 Kartu Tonal Modern)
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
                    icon = Icons.Rounded.NotificationsActive,
                    iconBg = Color(0xFFFFF1F2),
                    iconTint = HimeEveCrimson,
                    title = "Notifikasi & Rilisan",
                    subtitle = if (state.inboxUnreadCount > 0) "${state.inboxUnreadCount} pesan baru" else "Cek pembaruan rilis",
                    showAlertDot = state.inboxUnreadCount > 0,
                    onClick = { navController.navigate("Inbox screen") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickUtilityTile(
                    icon = Icons.Rounded.Tune,
                    iconBg = HimeEveAccentSoft,
                    iconTint = HimeEveAccent,
                    title = "Preferensi Player",
                    subtitle = "${settings.defaultVideoQuality} · ${if (settings.autoNextEpisode) "Auto-Next" else "Manual"}",
                    onClick = { navController.navigate("Settings screen") },
                    modifier = Modifier.weight(1f)
                )
                QuickUtilityTile(
                    icon = Icons.Rounded.CleaningServices,
                    iconBg = Color(0xFFECFDF5),
                    iconTint = Color(0xFF059669),
                    title = "Bersihkan Cache",
                    subtitle = HimeEvePreferences.formatCacheMb(cacheBytes),
                    onClick = {
                        HimeEvePreferences.clearAppCache(context)
                        runCatching { HomeCatalogDiskCache.clear(context) }
                        runCatching { PosterArtworkResolver.clearDiskCache(context) }
                        cacheBytes = 0L
                        Toast.makeText(context, "Cache dibersihkan (0 MB)", Toast.LENGTH_SHORT).show()
                    },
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

    if (showAccountDialog) {
        val currentUser = user
        if (currentUser != null) {
            AlertDialog(
                onDismissRequest = { if (!isSavingProfile) showAccountDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(HimeEveAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                (editedDisplayName.ifBlank { currentUser.displayName }).take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Column {
                            Text("Detail & Edit Profil", color = HimeEveInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(
                                "Login via ${currentUser.method.replaceFirstChar { it.uppercase() }}",
                                color = HimeEveMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Akun: ${currentUser.identifier}", color = HimeEveMuted, fontSize = 12.sp)
                        OutlinedTextField(
                            value = editedDisplayName,
                            onValueChange = { if (it.length <= 40) editedDisplayName = it },
                            label = { Text("Nama Tampilan") },
                            singleLine = true,
                            enabled = !isSavingProfile,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isSavingProfile && editedDisplayName.trim().length >= 2,
                        onClick = {
                            isSavingProfile = true
                            scope.launch {
                                val res = FirebaseAuthRepository.updateDisplayName(context, editedDisplayName)
                                res.onSuccess { updated ->
                                    FirestoreSyncRepository.upsertUserProfile(context.applicationContext, updated)
                                    profileSummary = SocialRepository.loadProfileSummary(context.applicationContext, updated)
                                    Toast.makeText(context, "Profil diperbarui", Toast.LENGTH_SHORT).show()
                                    showAccountDialog = false
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Gagal menyimpan profil", Toast.LENGTH_SHORT).show()
                                }
                                isSavingProfile = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent)
                    ) {
                        Text(if (isSavingProfile) "Menyimpan..." else "Simpan", color = Color.White)
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            enabled = !isSavingProfile,
                            onClick = {
                                FirebaseAuthRepository.signOut(context)
                                showAccountDialog = false
                                Toast.makeText(context, "Berhasil keluar", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("Keluar", color = HimeEveCrimson)
                        }
                        TextButton(
                            enabled = !isSavingProfile,
                            onClick = { showAccountDialog = false }
                        ) {
                            Text("Tutup", color = HimeEveMuted)
                        }
                    }
                },
                containerColor = HimeEveSurface
            )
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
            AnimatedCounterText(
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
