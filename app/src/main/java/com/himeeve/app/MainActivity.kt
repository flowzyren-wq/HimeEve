package com.himeeve.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.himeeve.app.navigation.navigation
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.ui.theme.HimeEveTheme
import com.himeeve.app.utils.AppReleaseInfo
import com.himeeve.app.utils.AppUpdateChecker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
            var manifestSyncEpoch by remember { androidx.compose.runtime.mutableIntStateOf(0) }

            LaunchedEffect(Unit) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        CuratedCatalogAdapter.warmFromLocal(applicationContext)
                        IptvOrgAdapter.warmFromLocal(applicationContext)
                        ProviderRegistry.warmCache(applicationContext)
                    }
                    runCatching {
                        CuratedCatalogAdapter.syncRemoteIfStale(applicationContext)
                        IptvOrgAdapter.syncRemoteIfStale(applicationContext)
                        val synced = ProviderRegistry.autoSyncIfStale(applicationContext)
                        ProviderRegistry.warmCache(applicationContext)
                        if ((synced.getOrNull() ?: 0) > 0) {
                            manifestSyncEpoch++
                        }
                    }
                }
                val currentVersion = runCatching {
                    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
                }.getOrDefault("1.7.2")
                val info = AppUpdateChecker.checkLatest(currentVersion)
                if (info?.isNewer == true) {
                    availableUpdate = info
                }
            }

            HimeEveTheme {
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = true
                        isAppearanceLightNavigationBars = true
                    }
                }

                availableUpdate?.let { update ->
                    AlertDialog(
                        onDismissRequest = { availableUpdate = null },
                        title = { Text("Update HimeEve v${update.latestTag}") },
                        text = {
                            Text(
                                update.notes.ifBlank {
                                    "Versi terbaru HimeEve sudah tersedia. Unduh sekarang untuk fitur dan perbaikan terbaru."
                                }
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                                    }
                                    availableUpdate = null
                                }
                            ) { Text("Update") }
                        },
                        dismissButton = {
                            TextButton(onClick = { availableUpdate = null }) {
                                Text("Nanti")
                            }
                        }
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    navigation(manifestSyncEpoch = manifestSyncEpoch)
                }
            }
        }
    }
}
