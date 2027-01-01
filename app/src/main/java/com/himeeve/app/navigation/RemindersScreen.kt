package com.himeeve.app.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.HimeEvePoster
import com.himeeve.app.ui.components.bounceClick
import com.himeeve.app.ui.components.himeEveSharedPoster
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.utils.EpisodeReminderManager
import com.himeeve.app.utils.FollowedSeries

@Composable
fun RemindersScreen(navController: NavController) {
    val context = LocalContext.current
    var reminders by remember { mutableStateOf<List<FollowedSeries>>(emptyList()) }
    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        Toast.makeText(
            context,
            if (granted) "Notifikasi episode aktif" else "Izin notifikasi ditolak",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun loadReminders() {
        reminders = EpisodeReminderManager.getFollowed(context)
    }

    LaunchedEffect(Unit) { loadReminders() }

    Scaffold(
        containerColor = HimeEveBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HimeEveBackground)
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = HimeEveInk)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pengingat Episode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = HimeEveInk)
                    Text("${reminders.size} serial diikuti", fontSize = 12.sp, color = HimeEveMuted)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFF7ED),
                    border = BorderStroke(1.dp, Color(0xFFFDBA74)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFEA580C), modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Izin notifikasi belum aktif", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HimeEveInk)
                            Text("Aktifkan agar pengingat episode baru bisa tampil di perangkat.", fontSize = 11.sp, color = HimeEveMuted)
                        }
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Izinkan", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            if (reminders.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = HimeEveAccentSoft, modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(28.dp))
                            }
                        }
                        Text("Belum ada pengingat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = HimeEveInk)
                        Text(
                            "Ketuk ikon lonceng di halaman detail anime, donghua, atau tokusatsu untuk menerima notifikasi episode baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HimeEveMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Button(
                            onClick = { navController.navigate("Home screen") { launchSingleTop = true } },
                            colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Jelajahi Serial", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(reminders, key = { it.seriesId }) { item ->
                        Surface(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .bounceClick(pressedScale = 0.97f) {
                                    navController.navigate("Details screen/serie/${item.seriesId}")
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = HimeEveSurface,
                            border = BorderStroke(0.5.dp, HimeEveLine.copy(alpha = 0.75f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HimeEvePoster(
                                    title = item.title,
                                    posterUrl = item.poster,
                                    type = "serie",
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 82.dp)
                                        .himeEveSharedPoster("poster_serie_${item.seriesId}")
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = HimeEveInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Dipantau: ${item.knownSeasonKeys.size} musim · ${item.knownEpisodeKeys.size} episode",
                                        fontSize = 12.sp,
                                        color = HimeEveMuted
                                    )
                                }
                                IconButton(onClick = {
                                    EpisodeReminderManager.unfollow(context, item.seriesId)
                                    loadReminders()
                                    Toast.makeText(context, "Pengingat ${item.title} dimatikan", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Matikan pengingat", tint = HimeEveAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

