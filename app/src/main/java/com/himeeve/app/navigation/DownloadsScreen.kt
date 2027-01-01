package com.himeeve.app.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.ShimmerDownloadCard
import com.himeeve.app.ui.components.bounceClick
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.DownloadService
import com.himeeve.app.downloads.HimeEveDownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.himeeve.app.models.DownloadItem
import com.himeeve.app.models.DownloadStatus
import com.himeeve.app.models.PublicExportState
import com.himeeve.app.downloads.HimeEveDownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@OptIn(UnstableApi::class)
@Composable
fun DownloadsScreen(navController: NavController) {
    val context = LocalContext.current
    val managerResult = remember(context) { runCatching { HimeEveDownloadManager.getDownloadManager(context) } }
    val manager = managerResult.getOrNull()
    var downloads by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    var isRefreshing by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(manager, refreshToken) {
        if (manager == null) {
            loadError = managerResult.exceptionOrNull()?.message ?: "Unduhan gagal diinisialisasi"
            isRefreshing = false
            return@LaunchedEffect
        }
        var serviceRequestedForCurrentQueue = false
        while (true) {
            val result = withContext(Dispatchers.IO) {
                runCatching { HimeEveDownloadManager.getDownloads(context) }
            }
            result.onSuccess { items ->
                downloads = items
                loadError = null
                val hasPendingWork = items.any {
                    it.status == DownloadStatus.QUEUED ||
                        it.status == DownloadStatus.DOWNLOADING ||
                        it.status == DownloadStatus.RESTARTING
                }
                if (!hasPendingWork) {
                    serviceRequestedForCurrentQueue = false
                } else if (!serviceRequestedForCurrentQueue) {
                    serviceRequestedForCurrentQueue = true
                    runCatching {
                        DownloadService.startForeground(context, HimeEveDownloadService::class.java)
                    }.onFailure { error ->
                        Toast.makeText(
                            context,
                            error.message ?: "Tidak bisa melanjutkan unduhan di latar belakang",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }.onFailure {
                loadError = it.message ?: "Gagal membaca daftar unduhan"
            }
            isRefreshing = false
            delay(1_500)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Unduhan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (downloads.isEmpty()) "Tersimpan untuk ditonton offline" else "${downloads.size} judul tersimpan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            isRefreshing && downloads.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShimmerDownloadCard(count = 4)
            }
            loadError != null && downloads.isEmpty() -> DownloadLoadError(
                message = loadError.orEmpty(),
                onRetry = { isRefreshing = true; refreshToken++ }
            )
            downloads.isEmpty() -> EmptyDownloadsState(
                onBrowse = { navController.navigate("Home screen") { launchSingleTop = true } }
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(downloads, key = { it.id }) { item ->
                    DownloadCard(
                        item = item,
                        modifier = Modifier.animateItem(),
                        onPause = {
                            performDownloadAction(context, "Tidak bisa menjeda unduhan ini") {
                                HimeEveDownloadManager.pause(context, item.id)
                            }
                        },
                        onResume = {
                            performDownloadAction(context, "Tidak bisa melanjutkan unduhan ini") {
                                HimeEveDownloadManager.resume(context, item.id)
                            }
                        },
                        onRetry = {
                            performDownloadAction(context, "Tidak bisa mencoba ulang unduhan") {
                                HimeEveDownloadManager.retry(context, item)
                            }
                        },
                        onRemove = {
                            performDownloadAction(context, "Tidak bisa menghapus unduhan ini") {
                                HimeEveDownloadManager.remove(context, item.id)
                            }
                        },
                        onPlay = { openDownloadedItem(navController, item) },
                        onOpenPublicFile = { openPublicDownload(context, item.publicExportUri) },
                        onRetryPublicExport = {
                            HimeEveDownloadManager.retryPublicExport(context, item)
                            refreshToken++
                        }
                    )
                }
            }
        }
    }
}

private inline fun performDownloadAction(
    context: android.content.Context,
    fallbackMessage: String,
    action: () -> Unit
) {
    runCatching(action).onFailure { error ->
        Toast.makeText(context, error.message ?: fallbackMessage, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun DownloadLoadError(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(38.dp)
            )
            Text("Unduhan tidak tersedia", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            OutlinedButton(onClick = onRetry) { Text("Coba lagi") }
        }
    }
}

@Composable
private fun EmptyDownloadsState(onBrowse: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.mascot_fox_sleeping),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.size(128.dp)
            )
            Text("Belum ada unduhan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Buka film atau series, pilih kualitas lalu ketuk Unduh. Daftar tontonan offline akan muncul di sini.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Button(
                onClick = onBrowse,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = com.himeeve.app.ui.theme.HimeEveAccent)
            ) {
                Text("Jelajahi Katalog", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadCard(
    item: DownloadItem,
    modifier: Modifier = Modifier,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onPlay: () -> Unit,
    onOpenPublicFile: () -> Unit,
    onRetryPublicExport: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (item.status == DownloadStatus.COMPLETED) {
                    Modifier.bounceClick(pressedScale = 0.98f, onClick = onPlay)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, com.himeeve.app.ui.theme.HimeEveLine)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier.size(width = 92.dp, height = 126.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                com.himeeve.app.ui.components.HimeEvePoster(
                    title = item.title,
                    posterUrl = item.posterUrl,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(item.quality, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    StatusIcon(item.status)
                    Text(statusLabel(item), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }

                when (item.status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.RESTARTING -> {
                        if (item.percentDownloaded >= 0f) {
                            LinearProgressIndicator(
                                progress = { (item.percentDownloaded / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = colors.primary,
                                trackColor = colors.surfaceVariant
                            )
                            val progressText = if (item.contentLength > 0L) {
                                "${item.percentDownloaded.toInt()}% · ${Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, item.bytesDownloaded)} / ${Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, item.contentLength)}"
                            } else {
                                "${Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, item.bytesDownloaded)} terunduh"
                            }
                            Text(progressText, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = colors.primary)
                            Text("Menyiapkan unduhan…", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, item.bytesDownloaded),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            when (item.publicExportState) {
                                PublicExportState.NOT_AVAILABLE -> Text(
                                    "Tersedia offline di HimeEve. Stream ini bukan file MP4 tunggal.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                PublicExportState.NOT_STARTED, PublicExportState.QUEUED -> Text(
                                    "Menyiapkan salinan ke folder Unduhan…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                PublicExportState.COPYING -> Text(
                                    "Menyimpan salinan ke folder Unduhan…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary
                                )
                                PublicExportState.SAVED -> Text(
                                    "Juga tersimpan di Downloads / HimeEve",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                PublicExportState.FAILED -> Text(
                                    item.publicExportError ?: "Gagal menyimpan salinan ke folder Unduhan.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.error,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    DownloadStatus.FAILED -> {
                        Text("Sumber tidak bisa diunduh. Kamu dapat mencoba ulang atau menghapusnya.", style = MaterialTheme.typography.labelSmall, color = colors.error)
                    }
                    else -> Unit
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (item.status) {
                        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.RESTARTING -> {
                            OutlinedButton(onClick = onPause, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp)) {
                                Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Jeda", fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }
                        DownloadStatus.PAUSED -> {
                            Button(onClick = onResume, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Lanjut", fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }
                        DownloadStatus.COMPLETED -> {
                            Button(
                                onClick = onPlay,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Putar", fontSize = 11.sp, maxLines = 1, softWrap = false)
                            }
                            when (item.publicExportState) {
                                PublicExportState.SAVED -> OutlinedButton(
                                    onClick = onOpenPublicFile,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Buka file", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                }
                                PublicExportState.FAILED -> OutlinedButton(
                                    onClick = onRetryPublicExport,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Simpan ulang", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                }
                                else -> Unit
                            }
                        }
                        DownloadStatus.FAILED -> {
                            OutlinedButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Coba lagi", fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }
                        else -> Unit
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus unduhan", tint = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusIcon(status: DownloadStatus) {
    val icon = when (status) {
        DownloadStatus.COMPLETED -> Icons.Rounded.CheckCircle
        DownloadStatus.FAILED -> Icons.Rounded.ErrorOutline
        DownloadStatus.PAUSED -> Icons.Rounded.Pause
        DownloadStatus.REMOVING -> Icons.Rounded.DeleteOutline
        else -> Icons.Rounded.Schedule
    }
    val tint = when (status) {
        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
}

private fun statusLabel(item: DownloadItem): String = when (item.status) {
    DownloadStatus.QUEUED -> "Dalam antrean"
    DownloadStatus.DOWNLOADING -> "Mengunduh"
    DownloadStatus.PAUSED -> "Dijeda"
    DownloadStatus.COMPLETED -> "Tersedia offline"
    DownloadStatus.FAILED -> "Unduhan gagal (${item.failureReason})"
    DownloadStatus.REMOVING -> "Menghapus"
    DownloadStatus.RESTARTING -> "Memulai ulang"
}


private fun openPublicDownload(context: android.content.Context, value: String?) {
    if (value.isNullOrBlank()) return
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.parse(value), "video/mp4")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada aplikasi pemutar video untuk membuka file ini.", Toast.LENGTH_LONG).show()
    } catch (error: Exception) {
        Toast.makeText(context, error.message ?: "Tidak bisa membuka video yang tersimpan.", Toast.LENGTH_LONG).show()
    }
}

private fun openDownloadedItem(navController: NavController, item: DownloadItem) {
    val sourcesJson = JSONArray().put(
        JSONObject()
            .put("id", 0)
            .put("quality", item.quality)
            .put("type", item.type)
            .put("url", item.url)
    ).toString()

    navController.currentBackStackEntry?.savedStateHandle?.apply {
        set("himeeve_player_title", item.title)
        set("himeeve_player_url", item.url)
        set("himeeve_player_sources", sourcesJson)
        set("himeeve_player_offline", true)
    }
    navController.navigate("Player screen")
}
