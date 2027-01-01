package com.himeeve.app.navigation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.repository.HomeCatalogDiskCache
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveCrimson
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.utils.HimeEvePreferences
import com.himeeve.app.utils.HimeEveSettingsSnapshot
import com.himeeve.app.utils.PosterArtworkResolver
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object AppSettingsManager {
    fun isAutoNextEnabled(context: Context): Boolean =
        runCatching { HimeEvePreferences.getSnapshotBlocking(context).autoNextEpisode }.getOrDefault(true)

    fun setAutoNextEnabled(context: Context, enabled: Boolean) {
        runBlocking { HimeEvePreferences.setAutoNextEpisode(context, enabled) }
    }

    fun getPreferredQuality(context: Context): String {
        val raw = runCatching { HimeEvePreferences.getSnapshotBlocking(context).defaultVideoQuality }.getOrDefault("Otomatis")
        return if (raw == "Otomatis") "Auto" else raw
    }

    fun setPreferredQuality(context: Context, quality: String) {
        val mapped = if (quality == "Auto") "Otomatis" else quality
        runBlocking { HimeEvePreferences.setDefaultVideoQuality(context, mapped) }
    }
}

@Composable
fun SettingsScreen(
    navController: NavController,
    movieViewModel: MovieViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val settings by HimeEvePreferences.observeSettings(context)
        .collectAsState(initial = HimeEveSettingsSnapshot())

    var cacheBytes by remember {
        mutableLongStateOf(runCatching { HimeEvePreferences.computeAppCacheBytes(context) }.getOrDefault(0L))
    }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            HimeEvePreferences.setNewReleaseNotifEnabled(context, granted)
            if (granted) {
                Toast.makeText(context, "Notifikasi Rilisan Baru diaktifkan", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Izin notifikasi ditolak", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val providerCount = remember {
        runCatching { ProviderRegistry.loadAll(context).count { !it.disabled } }.getOrDefault(0)
    }
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "3.1.0"
    }

    Scaffold(containerColor = HimeEveBackground) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = HimeEveInk)
                }
                Text(
                    "Pengaturan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = HimeEveInk,
                    fontWeight = FontWeight.Bold
                )
            }

            // 1. Pemutaran & Player
            SettingsSectionLabel("Pemutaran & Player")
            SettingsExpressiveGroupCard {
                SettingsClickRow(
                    icon = Icons.Rounded.HighQuality,
                    title = "Kualitas Video Default",
                    subtitle = "Saat ini: ${settings.defaultVideoQuality}",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showQualityDialog = true
                    }
                )
                SettingsDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.SkipNext,
                    title = "Auto-Next Episode",
                    subtitle = "Lanjutkan episode berikutnya secara otomatis",
                    checked = settings.autoNextEpisode,
                    onCheckedChange = { enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch { HimeEvePreferences.setAutoNextEpisode(context, enabled) }
                    }
                )
                SettingsDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.PictureInPictureAlt,
                    title = "Mode PiP Otomatis",
                    subtitle = "Kecilkan video ke Picture-in-Picture saat keluar layar",
                    checked = settings.autoPipEnabled,
                    onCheckedChange = { enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch { HimeEvePreferences.setAutoPipEnabled(context, enabled) }
                    }
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.Subtitles,
                    title = "Ukuran Subtitle",
                    subtitle = "Saat ini: ${settings.subtitleSize}",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSubtitleDialog = true
                    }
                )
            }

            // 2. Unduhan & Penyimpanan
            SettingsSectionLabel("Unduhan & Penyimpanan")
            SettingsExpressiveGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.Wifi,
                    title = "Unduh Hanya via Wi-Fi",
                    subtitle = "Hemat kuota seluler saat menyimpan episode offline",
                    checked = settings.downloadWifiOnly,
                    onCheckedChange = { enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch { HimeEvePreferences.setDownloadWifiOnly(context, enabled) }
                    }
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Bersihkan Cache",
                    subtitle = "Terpakai: ${HimeEvePreferences.formatCacheMb(cacheBytes)} · Ketuk untuk membersihkan",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        HimeEvePreferences.clearAppCache(context)
                        runCatching { HomeCatalogDiskCache.clear(context) }
                        runCatching { PosterArtworkResolver.clearDiskCache(context) }
                        runCatching { ProviderRegistry.resetHealth(context) }
                        cacheBytes = 0L
                        movieViewModel.retryCatalog()
                        Toast.makeText(context, "Cache dibersihkan (0 MB)", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // 3. Notifikasi & Privasi
            SettingsSectionLabel("Notifikasi & Privasi")
            SettingsExpressiveGroupCard {
                val toggleNewReleaseNotif: (Boolean) -> Unit = { wantEnable ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (wantEnable && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.POST_NOTIFICATIONS
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        scope.launch {
                            HimeEvePreferences.setNewReleaseNotifEnabled(context, wantEnable)
                        }
                    }
                }
                SettingsToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifikasi Rilisan Baru",
                    subtitle = "Beri tahu otomatis saat anime, film, atau tokusatsu baru rilis",
                    checked = settings.newReleaseNotifEnabled,
                    onCheckedChange = toggleNewReleaseNotif
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Hapus Riwayat Pencarian & Tontonan",
                    subtitle = "Bersihkan jejak tontonan lokal di perangkat ini",
                    iconTint = HimeEveCrimson,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showClearHistoryDialog = true
                    }
                )
            }

            // 4. Tentang HimeEve
            SettingsSectionLabel("Tentang HimeEve")
            SettingsExpressiveGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = HimeEveAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Versi Aplikasi", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
                        Text("v$versionName · $providerCount sumber aktif terverifikasi", fontSize = 12.sp, color = HimeEveMuted)
                    }
                }
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Cek Pembaruan",
                    subtitle = "Buka halaman rilis resmi HimeEve",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/flowzyren-wq/HimeEve/releases/latest"))
                            )
                        }
                    }
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Laporkan Masalah",
                    subtitle = "Kirim laporan bug atau kendala stream",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/flowzyren-wq/HimeEve/issues/new"))
                            )
                        }
                    }
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Kualitas Video Default", color = HimeEveInk, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    HimeEvePreferences.QUALITY_OPTIONS.forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { HimeEvePreferences.setDefaultVideoQuality(context, q) }
                                    showQualityDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.defaultVideoQuality == q,
                                onClick = {
                                    scope.launch { HimeEvePreferences.setDefaultVideoQuality(context, q) }
                                    showQualityDialog = false
                                }
                            )
                            Text(q, color = HimeEveInk)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQualityDialog = false }) { Text("Tutup", color = HimeEveAccent) } },
            containerColor = HimeEveSurface
        )
    }

    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            title = { Text("Ukuran Subtitle", color = HimeEveInk, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    HimeEvePreferences.SUBTITLE_SIZE_OPTIONS.forEach { size ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { HimeEvePreferences.setSubtitleSize(context, size) }
                                    showSubtitleDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.subtitleSize == size,
                                onClick = {
                                    scope.launch { HimeEvePreferences.setSubtitleSize(context, size) }
                                    showSubtitleDialog = false
                                }
                            )
                            Text(size, color = HimeEveInk)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSubtitleDialog = false }) { Text("Tutup", color = HimeEveAccent) } },
            containerColor = HimeEveSurface
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Hapus Riwayat?", color = HimeEveInk, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Semua riwayat tontonan dan pencarian lokal di perangkat ini akan dihapus permanen.",
                    color = HimeEveMuted,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        HimeEvePreferences.clearSearchAndWatchHistory(context)
                        movieViewModel.clearWatchHistory(context)
                        showClearHistoryDialog = false
                        Toast.makeText(context, "Riwayat pencarian & tontonan dihapus", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = HimeEveCrimson)
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Batal", color = HimeEveMuted)
                }
            },
            containerColor = HimeEveSurface
        )
    }
}

@Composable
private fun SettingsSectionLabel(title: String) {
    Text(
        title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = HimeEveMuted,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsExpressiveGroupCard(content: @Composable () -> Unit) {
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
private fun SettingsDivider() {
    HorizontalDivider(color = HimeEveLine.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = HimeEveAccent)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
            Text(subtitle, fontSize = 12.sp, color = HimeEveMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

@Composable
private fun SettingsClickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = HimeEveAccent,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
            Text(subtitle, fontSize = 12.sp, color = HimeEveMuted)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = HimeEveMuted)
    }
}
