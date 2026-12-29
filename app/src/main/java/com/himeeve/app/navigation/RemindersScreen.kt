package com.himeeve.app.navigation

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.HimeEvePoster
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.utils.EpisodeReminderManager
import com.himeeve.app.utils.FollowedSeriesReminder

@Composable
fun RemindersScreen(navController: NavController) {
    val context = LocalContext.current
    var reminders by remember { mutableStateOf<List<FollowedSeriesReminder>>(emptyList()) }

    fun loadReminders() {
        reminders = EpisodeReminderManager.getFollowedSeries(context)
    }

    LaunchedEffect(Unit) { loadReminders() }

    Scaffold(
        containerColor = HimeEveBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HimeEveBackground)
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
        if (reminders.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = HimeEveAccentSoft, modifier = Modifier.size(64.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text("Belum ada pengingat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = HimeEveInk)
                    Text(
                        "Ketuk ikon lonceng di halaman detail anime atau tokusatsu untuk menerima notifikasi episode baru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = HimeEveMuted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reminders, key = { it.seriesId }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable {
                            navController.navigate("Details screen/serie/${item.seriesId}")
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = HimeEveSurface,
                        border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HimeEvePoster(
                                title = item.title,
                                posterUrl = item.posterUrl,
                                type = "serie",
                                modifier = Modifier.size(width = 58.dp, height = 82.dp).clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = HimeEveInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "Dipantau: ${item.knownSeasonCount} musim · ${item.knownEpisodeCount} episode",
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
