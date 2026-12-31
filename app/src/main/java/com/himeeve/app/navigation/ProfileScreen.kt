package com.himeeve.app.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.HimeEvePoster
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.utils.WatchHistoryEntry
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.launch

/**
 * LokLok-structured Profile ("Saya") tab for HimeEve using HimeEve's existing theme.
 *
 * Composition (no VIP, no Wallet, no Coin tasks):
 * 1. Top bar: Inbox envelope icon with unread badge at top-left.
 * 2. Profile header: circular avatar + bold username `>` + `X Telah Mengikuti · X Fans`.
 * 3. Watch History card (`🕒 Riwayat Tontonan >`) with horizontal landscape thumbnail carousel
 *    embedding compact `S1:E3` / `%` label + bottom progress bar inside the image.
 * 4. Konten Saya card: `Pengingat`, `Koleksi Saya`, `Unduh`.
 * 5. Preferensi & Komunitas cards: `Pengaturan` and verified community links.
 */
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
    var profileSummary by remember { mutableStateOf<SocialProfileSummary?>(null) }
    var showFullHistoryDialog by remember { mutableStateOf(false) }
    var connectionsDialogTitle by remember { mutableStateOf<String?>(null) }
    var connectionsList by remember { mutableStateOf<List<SocialProfileSummary>>(emptyList()) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var editedDisplayName by remember { mutableStateOf("") }
    var isSavingProfile by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        movieViewModel.loadWatchHistory(context)
        movieViewModel.refreshInboxUnreadCount(context)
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HimeEveBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar: Inbox at top-left (consistent with Home)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.navigate("Inbox screen") }) {
                BadgedBox(
                    badge = {
                        if (state.inboxUnreadCount > 0) {
                            Badge(containerColor = HimeEveAccent, contentColor = Color.White) {
                                Text(
                                    if (state.inboxUnreadCount > 99) "99+" else state.inboxUnreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                ) {
                    Icon(Icons.Rounded.MailOutline, contentDescription = "Inbox", tint = HimeEveInk, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            if (user != null) {
                IconButton(onClick = {
                    FirebaseAuthRepository.signOut(context)
                    Toast.makeText(context, "Berhasil keluar", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Keluar", tint = HimeEveMuted)
                }
            }
        }

        // Profile Header (Avatar + Username > + Following · Fans)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    val active = user
                    if (active == null) {
                        navController.navigate("Login screen")
                    } else {
                        editedDisplayName = profileSummary?.displayName ?: active.displayName
                        showAccountDialog = true
                    }
                }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val activeUser = user
            if (activeUser == null) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = HimeEveSurface,
                    border = BorderStroke(1.dp, HimeEveLine)
                ) {
                    AsyncImage(
                        model = R.drawable.mascot_hime_splash,
                        contentDescription = "HimeEve",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().padding(4.dp).clip(CircleShape)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Masuk / Daftar", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = HimeEveInk)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = HimeEveMuted, modifier = Modifier.size(20.dp))
                    }
                    Text("0 Telah Mengikuti · 0 Fans", fontSize = 12.sp, color = HimeEveMuted)
                }
            } else {
                val u = activeUser
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(HimeEveAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        u.displayName.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            profileSummary?.displayName ?: u.displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = HimeEveInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = HimeEveMuted, modifier = Modifier.size(20.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${profileSummary?.followingCount ?: 0} Telah Mengikuti",
                            fontSize = 12.sp,
                            color = HimeEveMuted,
                            modifier = Modifier.clickable {
                                scope.launch {
                                    connectionsList = SocialRepository.listConnections(context, fansMode = false)
                                    connectionsDialogTitle = "Telah Mengikuti"
                                }
                            }
                        )
                        Text(
                            "${profileSummary?.fansCount ?: 0} Fans",
                            fontSize = 12.sp,
                            color = HimeEveMuted,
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
        }

        // Section: Riwayat Tontonan (LokLok grouped card with embedded horizontal carousel)
        ProfileSectionTitle("Riwayat Tontonan")
        ProfileGroupCard {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFullHistoryDialog = true }
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = HimeEveInk, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Riwayat Tontonan", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = HimeEveInk, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Lihat semua riwayat", tint = HimeEveMuted, modifier = Modifier.size(20.dp))
                }

                if (state.watchHistory.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = R.drawable.mascot_fox_sleeping),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            "Belum ada tontonan tercatat. Judul yang kamu putar akan muncul di sini.",
                            fontSize = 12.sp,
                            color = HimeEveMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.watchHistory.take(15), key = { it.key }) { entry ->
                            WatchHistoryThumbnailCard(
                                entry = entry,
                                onClick = {
                                    val t = Uri.encode(entry.title)
                                    val p = Uri.encode(entry.posterUrl.ifBlank { entry.coverUrl })
                                    navController.navigate("Details screen/${entry.type}/${entry.id}?title=$t&poster=$p")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Section: Konten Saya (Pengingat, Koleksi Saya, Unduh)
        ProfileSectionTitle("Konten Saya")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.Notifications,
                title = "Pengingat",
                subtitle = "Kelola notifikasi episode baru",
                onClick = { navController.navigate("Reminders screen") }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.Bookmark,
                title = "Koleksi Saya",
                subtitle = "Watchlist & daftar tontonan",
                onClick = {
                    navController.navigate("Watchlist screen") {
                        popUpTo("Home screen") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.Download,
                title = "Unduh",
                subtitle = "Video tersimpan untuk offline",
                onClick = { navController.navigate("Downloads screen") }
            )
        }

        // Section: Preferensi
        ProfileSectionTitle("Preferensi")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.Settings,
                title = "Pengaturan",
                subtitle = "Pemutar, kualitas video, cache & info aplikasi",
                onClick = { navController.navigate("Settings screen") }
            )
        }

        // Section: Komunitas
        ProfileSectionTitle("Komunitas")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.MusicNote,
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

        Spacer(Modifier.height(14.dp))
    }

    if (showFullHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showFullHistoryDialog = false },
            title = {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Semua Riwayat Tontonan", color = HimeEveInk, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (state.watchHistory.isNotEmpty()) {
                        TextButton(onClick = {
                            movieViewModel.clearWatchHistory(context)
                            Toast.makeText(context, "Riwayat dihapus", Toast.LENGTH_SHORT).show()
                        }) { Text("Hapus Semua", color = HimeEveAccent, fontSize = 12.sp) }
                    }
                }
            },
            text = {
                if (state.watchHistory.isEmpty()) {
                    Text("Belum ada riwayat tontonan.", color = HimeEveMuted)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.watchHistory, key = { it.key }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HimeEveSurfaceSoft)
                                    .clickable {
                                        showFullHistoryDialog = false
                                        val t = Uri.encode(entry.title)
                                        val p = Uri.encode(entry.posterUrl.ifBlank { entry.coverUrl })
                                        navController.navigate("Details screen/${entry.type}/${entry.id}?title=$t&poster=$p")
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HimeEvePoster(
                                    title = entry.title,
                                    posterUrl = entry.coverUrl.ifBlank { entry.posterUrl },
                                    category = entry.category,
                                    type = entry.type,
                                    modifier = Modifier.size(width = 72.dp, height = 46.dp).clip(RoundedCornerShape(7.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f)) {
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
            },
            confirmButton = { TextButton(onClick = { showFullHistoryDialog = false }) { Text("Tutup", color = HimeEveAccent) } },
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
                            Text("Keluar", color = Color(0xFFD93025))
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

/**
 * Compact LokLok-style Watch History card:
 * Landscape thumbnail with bottom gradient scrim + `S1:E3` / `%` label + thin progress bar
 * embedded INSIDE the bottom edge of the image, and 1-line truncated title below.
 */
@Composable
fun WatchHistoryThumbnailCard(
    entry: WatchHistoryEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(136.dp).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(HimeEveSurfaceSoft)
        ) {
            HimeEvePoster(
                title = entry.title,
                posterUrl = entry.coverUrl.ifBlank { entry.posterUrl },
                category = entry.category,
                type = entry.type,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
            )
            Text(
                text = entry.compactBadgeLabel,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 7.dp, bottom = 6.dp)
            )
            if (entry.progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { entry.progressFraction },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = HimeEveAccent,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
        }
        Text(
            text = entry.title,
            color = HimeEveInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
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
        shape = RoundedCornerShape(18.dp),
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
    accentTint: Color = HimeEveAccent,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = HimeEveAccentSoft
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accentTint, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
            Text(subtitle, fontSize = 12.sp, color = HimeEveMuted)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = HimeEveMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
