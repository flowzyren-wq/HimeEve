package com.himeeve.app.navigation

import android.content.Context
import android.widget.Toast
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import com.himeeve.app.ui.components.AppText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.viewModel.MovieViewModel

object AppSettingsManager {
    private const val PREF = "himeeve_app_settings_v1"
    private const val KEY_AUTO_NEXT = "auto_next_episode"
    private const val KEY_QUALITY = "preferred_quality"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun isAutoNextEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_NEXT, true)
    fun setAutoNextEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_NEXT, enabled).apply()
    }

    fun getPreferredQuality(context: Context): String =
        prefs(context).getString(KEY_QUALITY, "Auto") ?: "Auto"

    fun setPreferredQuality(context: Context, quality: String) {
        prefs(context).edit().putString(KEY_QUALITY, quality).apply()
    }
}

@Composable
fun SettingsScreen(
    navController: NavController,
    movieViewModel: MovieViewModel
) {
    val context = LocalContext.current
    var autoNext by remember { mutableStateOf(AppSettingsManager.isAutoNextEnabled(context)) }
    var newReleaseNotifEnabled by remember {
        mutableStateOf(com.himeeve.app.utils.NewReleaseNotificationManager.isEnabled(context))
    }
    var preferredQuality by remember { mutableStateOf(AppSettingsManager.getPreferredQuality(context)) }
    var showQualityDialog by remember { mutableStateOf(false) }
    val notifPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            newReleaseNotifEnabled = true
            com.himeeve.app.utils.NewReleaseNotificationManager.setEnabled(context, true)
            Toast.makeText(context, "Notifikasi Rilisan Baru diaktifkan", Toast.LENGTH_SHORT).show()
        } else {
            newReleaseNotifEnabled = false
            com.himeeve.app.utils.NewReleaseNotificationManager.setEnabled(context, false)
            Toast.makeText(context, "Izin notifikasi ditolak", Toast.LENGTH_SHORT).show()
        }
    }
    val providerCount = remember {
        runCatching { ProviderRegistry.loadAll(context).count { !it.disabled } }.getOrDefault(0)
    }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
            .getOrDefault("1.9.3")
    }

    Scaffold(
        containerColor = HimeEveBackground,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(HimeEveBackground).padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = HimeEveInk)
                }
                Text("Pengaturan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = HimeEveInk)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Pemutar & Streaming", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HimeEveMuted, modifier = Modifier.padding(start = 6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = HimeEveSurface,
                border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.7f))
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = autoNext,
                                role = Role.Switch,
                                onValueChange = {
                                    autoNext = it
                                    AppSettingsManager.setAutoNextEnabled(context, it)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = HimeEveAccent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Putar episode berikutnya otomatis", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
                            Text("Lanjutkan ke episode selanjutnya saat selesai", fontSize = 12.sp, color = HimeEveMuted)
                        }
                        Switch(
                            checked = autoNext,
                            onCheckedChange = null,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    HorizontalDivider(color = HimeEveLine.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showQualityDialog = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = HimeEveAccent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Preferensi kualitas video", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
                            Text("Saat ini: $preferredQuality", fontSize = 12.sp, color = HimeEveMuted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = HimeEveMuted)
                    }
                }
            }

            Text("Notifikasi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HimeEveMuted, modifier = Modifier.padding(start = 6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = HimeEveSurface,
                border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.7f))
            ) {
                val toggleNewReleaseNotif: (Boolean) -> Unit = { wantEnable ->
                    if (wantEnable && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.POST_NOTIFICATIONS
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        newReleaseNotifEnabled = wantEnable
                        com.himeeve.app.utils.NewReleaseNotificationManager.setEnabled(context, wantEnable)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = newReleaseNotifEnabled,
                            role = Role.Switch,
                            onValueChange = toggleNewReleaseNotif
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = HimeEveAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notifikasi Rilisan Baru", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
                        Text("Beri tahu otomatis saat anime, film, atau tokusatsu baru rilis", fontSize = 12.sp, color = HimeEveMuted)
                    }
                    Switch(
                        checked = newReleaseNotifEnabled,
                        onCheckedChange = null,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }

            Text("Data & Aplikasi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HimeEveMuted, modifier = Modifier.padding(start = 6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = HimeEveSurface,
                border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.7f))
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            runCatching { context.cacheDir.deleteRecursively() }
                            runCatching { com.himeeve.app.repository.HomeCatalogDiskCache.clear(context) }
                            runCatching { com.himeeve.app.utils.PosterArtworkResolver.clearDiskCache(context) }
                            runCatching { ProviderRegistry.resetHealth(context) }
                            movieViewModel.retryCatalog()
                            Toast.makeText(context, "Cache dibersihkan & katalog dimuat ulang", Toast.LENGTH_SHORT).show()
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = HimeEveAccent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bersihkan cache gambar & katalog", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
                            Text("Muat ulang daftar provider terbaru", fontSize = 12.sp, color = HimeEveMuted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = HimeEveMuted)
                    }
                    HorizontalDivider(color = HimeEveLine.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = HimeEveAccent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tentang HimeEve", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HimeEveInk)
                            Text("Versi $versionName · $providerCount sumber aktif terverifikasi", fontSize = 12.sp, color = HimeEveMuted)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showQualityDialog) {
        val options = listOf("Auto", "1080p", "720p", "480p", "360p")
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Preferensi Kualitas", color = HimeEveInk) },
            text = {
                Column {
                    options.forEach { q ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                preferredQuality = q
                                AppSettingsManager.setPreferredQuality(context, q)
                                showQualityDialog = false
                            }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = preferredQuality == q, onClick = {
                                preferredQuality = q
                                AppSettingsManager.setPreferredQuality(context, q)
                                showQualityDialog = false
                            })
                            Text(q, color = HimeEveInk)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQualityDialog = false }) { Text("Tutup", color = HimeEveAccent) } },
            containerColor = HimeEveSurface
        )
    }
}
