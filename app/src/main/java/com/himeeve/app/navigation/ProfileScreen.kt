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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.himeeve.app.R
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.ProviderManagerDialog
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface

/**
 * LokLok-style Profile ("Me") screen for HimeEve.
 *
 * Community links (confirmed by owner):
 * - TikTok: @ngotakfc3
 * - Instagram: @ngotakfc
 */
@Composable
fun ProfileScreen(
    navController: NavHostController
) {
    val context = LocalContext.current
    val initialUser = remember { FirebaseAuthRepository.currentUser(context) }
    val userFlow = remember { FirebaseAuthRepository.observeAuthState(context) }
    val user by userFlow.collectAsState(initial = initialUser)
    androidx.compose.runtime.LaunchedEffect(user?.uid) {
        val current = user ?: return@LaunchedEffect
        com.himeeve.app.data.FirestoreSyncRepository.upsertUserProfile(context.applicationContext, current)
    }
    var showProviderDialog by remember { mutableStateOf(false) }
    var activeProviderCount by remember {
        mutableIntStateOf(runCatching { ProviderRegistry.loadAll(context).count { !it.disabled } }.getOrDefault(0))
    }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
            .getOrDefault("1.0.0")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HimeEveBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = HimeEveInk)
            }
            Text(
                "Profil & Akun",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HimeEveInk
            )
        }

        // Account Card (Guest -> Login CTA, Signed In -> Member info)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = HimeEveSurface,
            border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (user == null) {
                    Surface(
                        modifier = Modifier.size(60.dp),
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, HimeEveLine)
                    ) {
                        AsyncImage(
                            model = R.drawable.himeeve_logo,
                            contentDescription = "HimeEve",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Masuk ke HimeEve", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = HimeEveInk)
                        Text(
                            "Simpan watchlist & riwayat tonton",
                            fontSize = 12.sp,
                            color = HimeEveMuted
                        )
                    }
                    Button(
                        onClick = { navController.navigate("Login screen") },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)
                    ) {
                        Text("Masuk", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                } else {
                    val u = user!!
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(HimeEveAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            u.displayName.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.displayName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = HimeEveInk)
                        Text(u.identifier, fontSize = 12.sp, color = HimeEveMuted)
                        Spacer(Modifier.height(4.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = HimeEveAccentSoft) {
                            Text(
                                "Member · ${u.method.uppercase()}",
                                color = HimeEveAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    IconButton(onClick = {
                        FirebaseAuthRepository.signOut(context)
                        Toast.makeText(context, "Berhasil keluar", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Keluar", tint = HimeEveMuted)
                    }
                }
            }
        }

        // Group 1: Aktivitas Saya
        ProfileSectionTitle("Aktivitas Saya")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.Bookmark,
                title = "Watchlist & Koleksi",
                subtitle = "Daftar judul yang disimpan",
                onClick = { navController.navigate("Watchlist screen") }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.Download,
                title = "Unduhan Offline",
                subtitle = "Video tersimpan di perangkat",
                onClick = { navController.navigate("Downloads screen") }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.Notifications,
                title = "Pengingat Episode Baru",
                subtitle = "Aktifkan lewat halaman detail series",
                onClick = { Toast.makeText(context, "Atur pengingat di detail series favoritmu.", Toast.LENGTH_SHORT).show() }
            )
        }

        // Group 2: Komunitas (dikonfirmasi langsung oleh pemilik komunitas)
        ProfileSectionTitle("Komunitas")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.MusicNote,
                title = "TikTok · @ngotakfc3",
                subtitle = "Ikuti update & info komunitas NgotakFC",
                accentTint = HimeEveAccent,
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/@ngotakfc3"))
                        )
                    }.onFailure {
                        Toast.makeText(context, "Tidak bisa membuka TikTok.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.Info,
                title = "Instagram · @ngotakfc",
                subtitle = "Profil Instagram resmi komunitas NgotakFC",
                accentTint = HimeEveAccent,
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/ngotakfc/"))
                        )
                    }.onFailure {
                        Toast.makeText(context, "Tidak bisa membuka Instagram.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        // Group 3: Pengaturan
        ProfileSectionTitle("Pengaturan")
        ProfileGroupCard {
            ProfileMenuRow(
                icon = Icons.Rounded.Tune,
                title = "Kelola Provider",
                subtitle = "Tempel URL atau JSON · $activeProviderCount aktif",
                onClick = { showProviderDialog = true }
            )
            HorizontalDivider(color = HimeEveLine.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
                icon = Icons.Rounded.Info,
                title = "Tentang HimeEve",
                subtitle = "Versi $versionName · Ringan & Cepat",
                onClick = {}
            )
        }

        if (showProviderDialog) {
            ProviderManagerDialog(
                onDismiss = { showProviderDialog = false },
                onProvidersChanged = {
                    activeProviderCount = runCatching {
                        ProviderRegistry.loadAll(context).count { !it.disabled }
                    }.getOrDefault(activeProviderCount)
                }
            )
        }

        Spacer(Modifier.height(16.dp))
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
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(11.dp),
            color = HimeEveAccentSoft
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accentTint, modifier = Modifier.size(20.dp))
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
