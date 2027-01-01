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
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.ShimmerListCard
import com.himeeve.app.ui.components.bounceClick
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.data.InboxNotifType
import com.himeeve.app.data.InboxNotification
import com.himeeve.app.data.NotificationPreferences
import com.himeeve.app.data.SocialRepository
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.launch

@Composable
fun InboxScreen(
    navController: NavController,
    movieViewModel: MovieViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = remember { FirebaseAuthRepository.currentUser(context) }
    var notifications by remember { mutableStateOf<List<InboxNotification>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var unreadOnly by remember { mutableStateOf(false) }
    var showPrefDialog by remember { mutableStateOf(false) }
    var notifPrefs by remember { mutableStateOf(SocialRepository.getNotificationPreferences(context)) }

    fun reloadInbox() {
        scope.launch {
            isLoading = true
            notifications = SocialRepository.fetchInboxNotifications(context)
            isLoading = false
            movieViewModel.refreshInboxUnreadCount(context)
        }
    }

    LaunchedEffect(currentUser?.uid) {
        reloadInbox()
    }

    val displayed = remember(notifications, unreadOnly) {
        if (unreadOnly) notifications.filter { !it.read } else notifications
    }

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
                    Text("Inbox", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = HimeEveInk)
                    val unread = notifications.count { !it.read }
                    Text(
                        if (unread > 0) "$unread belum dibaca" else "Notifikasi aktivitas & sosial",
                        fontSize = 12.sp,
                        color = HimeEveMuted
                    )
                }
                if (notifications.any { !it.read }) {
                    IconButton(onClick = {
                        scope.launch {
                            SocialRepository.markAllNotificationsRead(context)
                            notifications = notifications.map { it.copy(read = true) }
                            movieViewModel.refreshInboxUnreadCount(context)
                            Toast.makeText(context, "Semua ditandai dibaca", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = "Tandai semua dibaca", tint = HimeEveAccent)
                    }
                }
                IconButton(onClick = { showPrefDialog = true }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Preferensi notifikasi", tint = HimeEveInk)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !unreadOnly,
                    onClick = { unreadOnly = false },
                    label = { Text("Semua (${notifications.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HimeEveAccent,
                        selectedLabelColor = Color.White,
                        containerColor = HimeEveSurfaceSoft,
                        labelColor = HimeEveMuted
                    )
                )
                FilterChip(
                    selected = unreadOnly,
                    onClick = { unreadOnly = true },
                    label = { Text("Belum dibaca (${notifications.count { !it.read }})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HimeEveAccent,
                        selectedLabelColor = Color.White,
                        containerColor = HimeEveSurfaceSoft,
                        labelColor = HimeEveMuted
                    )
                )
            }

            when {
                isLoading -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShimmerListCard(count = 4)
                }
                currentUser == null -> Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, color = HimeEveAccentSoft, modifier = Modifier.size(68.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MailOutline, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(30.dp))
                            }
                        }
                        Text("Masuk untuk membuka Inbox", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = HimeEveInk)
                        Text(
                            "Notifikasi like komentar, balasan, @mention, dan pengikut baru akan muncul di sini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HimeEveMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Button(
                            onClick = { navController.navigate("Login screen") },
                            colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Masuk sekarang", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                displayed.isEmpty() -> Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = HimeEveAccentSoft, modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(28.dp))
                            }
                        }
                        Text(if (unreadOnly) "Tidak ada yang belum dibaca" else "Inbox masih kosong", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = HimeEveInk)
                        Text(
                            "Interaksi komentar, like, balasan, dan pengikut baru akan tampil secara real-time di sini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HimeEveMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayed, key = { it.id }) { notif ->
                        Box(modifier = Modifier.animateItem()) {
                            InboxNotificationCard(
                                notif = notif,
                                onClick = {
                                    scope.launch {
                                        if (!notif.read) {
                                            SocialRepository.markNotificationRead(context, notif.id)
                                            notifications = notifications.map { if (it.id == notif.id) it.copy(read = true) else it }
                                            movieViewModel.refreshInboxUnreadCount(context)
                                        }
                                        if (notif.mediaId > 0 && notif.mediaType.isNotBlank()) {
                                            navController.navigate("Details screen/${notif.mediaType}/${notif.mediaId}")
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPrefDialog) {
        AlertDialog(
            onDismissRequest = { showPrefDialog = false },
            title = { Text("Preferensi Notifikasi", color = HimeEveInk, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrefToggleRow("Like pada komentar", notifPrefs.likesEnabled) {
                        notifPrefs = notifPrefs.copy(likesEnabled = it)
                        SocialRepository.saveNotificationPreferences(context, notifPrefs)
                    }
                    PrefToggleRow("Balasan komentar", notifPrefs.repliesEnabled) {
                        notifPrefs = notifPrefs.copy(repliesEnabled = it)
                        SocialRepository.saveNotificationPreferences(context, notifPrefs)
                    }
                    PrefToggleRow("Mention @username", notifPrefs.mentionsEnabled) {
                        notifPrefs = notifPrefs.copy(mentionsEnabled = it)
                        SocialRepository.saveNotificationPreferences(context, notifPrefs)
                    }
                    PrefToggleRow("Pengikut / Fans baru", notifPrefs.followersEnabled) {
                        notifPrefs = notifPrefs.copy(followersEnabled = it)
                        SocialRepository.saveNotificationPreferences(context, notifPrefs)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPrefDialog = false
                    reloadInbox()
                }) { Text("Selesai", color = HimeEveAccent) }
            },
            containerColor = HimeEveSurface
        )
    }
}

@Composable
private fun PrefToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = HimeEveInk, modifier = Modifier.weight(1f), fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun InboxNotificationCard(notif: InboxNotification, onClick: () -> Unit) {
    val (icon, tint) = notifVisuals(notif.type)
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (notif.read) HimeEveSurface else HimeEveAccentSoft.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (notif.read) HimeEveLine.copy(alpha = 0.65f) else HimeEveAccent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        notif.actorName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = HimeEveInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!notif.read) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(HimeEveAccent))
                    }
                    Spacer(Modifier.weight(1f))
                    Text(formatRelativeTime(notif.createdAtMs), fontSize = 11.sp, color = HimeEveMuted)
                }
                Text(notif.message, fontSize = 13.sp, color = HimeEveInk, lineHeight = 18.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (notif.mediaTitle.isNotBlank()) {
                    Text(notif.mediaTitle, fontSize = 11.sp, color = HimeEveAccent, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private fun notifVisuals(type: InboxNotifType): Pair<ImageVector, Color> = when (type) {
    InboxNotifType.COMMENT_LIKE -> Icons.Rounded.Favorite to Color(0xFFEF4444)
    InboxNotifType.COMMENT_REPLY -> Icons.AutoMirrored.Rounded.Reply to Color(0xFFFE6F01)
    InboxNotifType.MENTION -> Icons.Rounded.AlternateEmail to Color(0xFF2563EB)
    InboxNotifType.NEW_FOLLOWER -> Icons.Rounded.PersonAdd to Color(0xFF10B981)
    InboxNotifType.ANNOUNCEMENT -> Icons.Rounded.Campaign to Color(0xFFFE6F01)
    InboxNotifType.ACCOUNT -> Icons.Rounded.Notifications to Color(0xFF6B7280)
}

fun formatRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val sec = diff / 1000L
    val min = sec / 60L
    val hour = min / 60L
    val day = hour / 24L
    return when {
        sec < 60L -> "Baru saja"
        min < 60L -> "${min}m lalu"
        hour < 24L -> "${hour}j lalu"
        day < 30L -> "${day}h lalu"
        else -> "${day / 30L}bln lalu"
    }
}
