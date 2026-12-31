package com.himeeve.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.himeeve.app.navigation.navigation
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.ui.theme.HimeEveTheme
import com.himeeve.app.utils.AppReleaseInfo
import com.himeeve.app.utils.AppUpdateChecker
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private var warmDeepLinkIntent by mutableStateOf<Intent?>(null)
    @Volatile
    private var isInitialPreloadReady = false

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data?.scheme == "himeeve") {
            warmDeepLinkIntent = Intent(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !isInitialPreloadReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        com.himeeve.app.utils.NewReleaseNotificationManager.createChannel(this)
        val notificationPermissionLauncher = registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                com.himeeve.app.utils.NewReleaseNotificationManager.schedulePeriodicCheck(applicationContext)
            }
        }

        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                com.himeeve.app.network.HimeEveHttpClient.prewarmConnections()
                com.himeeve.app.utils.PosterArtworkResolver.warmFromDisk(applicationContext)
                CuratedCatalogAdapter.warmFromLocal(applicationContext)
                IptvOrgAdapter.warmFromLocal(applicationContext)
                ProviderRegistry.warmCache(applicationContext)

                val defaultHomeKey = com.himeeve.app.repository.HomeCatalogDiskCache.key("MOVIES", 0, "DEFAULT")
                val homeSnap = com.himeeve.app.repository.HomeCatalogDiskCache.load(applicationContext, defaultHomeKey)
                val latestSnap = com.himeeve.app.repository.HomeCatalogDiskCache.load(
                    applicationContext,
                    com.himeeve.app.viewModel.MovieViewModel.RILIS_BARU_CACHE_KEY
                )

                var homeItems = homeSnap?.items.orEmpty()
                var latestItems = latestSnap?.items.orEmpty()

                if (homeItems.isEmpty() && latestItems.isEmpty()) {
                    kotlinx.coroutines.withTimeoutOrNull(850L) {
                        val backendDef = async {
                            runCatching {
                                com.himeeve.app.providers.BackendCatalogAdapter.fetchByCategory("all", limitPerProvider = 12)
                            }.getOrDefault(emptyList())
                        }
                        val oploverzDef = async {
                            runCatching {
                                com.himeeve.app.providers.OploverzAdapter.fetchLatest(0).take(10)
                            }.getOrDefault(emptyList())
                        }
                        homeItems = backendDef.await()
                        latestItems = oploverzDef.await()
                    }
                }

                val curatedItems = CuratedCatalogAdapter.getBalancedHome()
                val priorityUrls = com.himeeve.app.utils.PosterPreloader.extractPriorityUrls(
                    movies = homeItems,
                    latestReleases = latestItems,
                    fallbackCurated = curatedItems,
                    maxCount = 16
                )
                com.himeeve.app.utils.PosterPreloader.preloadPriorityAndWait(
                    context = applicationContext,
                    urls = priorityUrls,
                    maxItems = 16,
                    timeoutMs = 1_250L
                )
                com.himeeve.app.utils.PosterPreloader.preloadBackground(
                    context = applicationContext,
                    items = latestItems + homeItems + curatedItems,
                    maxItems = 48
                )
            } finally {
                isInitialPreloadReady = true
            }
        }

        setContent {
            val scope = rememberCoroutineScope()
            var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
            var manifestSyncEpoch by remember { androidx.compose.runtime.mutableIntStateOf(0) }
            var isDownloadingUpdate by remember { mutableStateOf(false) }
            var updateProgress by remember { mutableFloatStateOf(0f) }
            var updateDownloadError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                    com.himeeve.app.utils.NewReleaseNotificationManager.isEnabled(applicationContext) &&
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        applicationContext,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    val prefs = getSharedPreferences("himeeve_perm_prompt_v1", MODE_PRIVATE)
                    if (!prefs.getBoolean("notif_asked", false)) {
                        prefs.edit().putBoolean("notif_asked", true).apply()
                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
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
                }.getOrDefault("1.8.0")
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
                        onDismissRequest = { if (!isDownloadingUpdate) availableUpdate = null },
                        title = { Text("Pembaruan HimeEve v${update.latestTag}") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    update.notes.ifBlank {
                                        "Versi terbaru HimeEve sudah tersedia. Unduh dan pasang sekarang untuk peningkatan performa dan fitur terbaru."
                                    }
                                )
                                if (isDownloadingUpdate) {
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { updateProgress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        "Mengunduh pembaruan… ${(updateProgress * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                updateDownloadError?.let { err ->
                                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                enabled = !isDownloadingUpdate,
                                onClick = {
                                    val directApk = update.apkDownloadUrl
                                    if (directApk.isBlank()) {
                                        runCatching {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                                        }
                                        availableUpdate = null
                                    } else {
                                        scope.launch {
                                            isDownloadingUpdate = true
                                            updateDownloadError = null
                                            updateProgress = 0f
                                            runCatching {
                                                val apkFile = AppUpdateChecker.downloadApk(
                                                    applicationContext,
                                                    directApk,
                                                    update.latestTag
                                                ) { pct -> updateProgress = pct }
                                                val launched = AppUpdateChecker.installApk(this@MainActivity, apkFile)
                                                if (launched) {
                                                    availableUpdate = null
                                                } else {
                                                    updateDownloadError = "Izinkan pemasangan dari sumber tidak dikenal terlebih dahulu, lalu tekan Pasang lagi."
                                                }
                                            }.onFailure { err ->
                                                updateDownloadError = err.message ?: "Unduhan gagal. Coba lewat browser."
                                            }
                                            isDownloadingUpdate = false
                                        }
                                    }
                                }
                            ) {
                                Text(if (update.apkDownloadUrl.isNotBlank()) "Unduh & Pasang" else "Update")
                            }
                        },
                        dismissButton = {
                            if (updateDownloadError != null && update.releaseUrl.isNotBlank()) {
                                TextButton(onClick = {
                                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl))) }
                                    availableUpdate = null
                                }) { Text("Buka Browser") }
                            } else {
                                TextButton(
                                    enabled = !isDownloadingUpdate,
                                    onClick = { availableUpdate = null }
                                ) { Text("Nanti") }
                            }
                        }
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    navigation(
                        manifestSyncEpoch = manifestSyncEpoch,
                        warmDeepLinkIntent = warmDeepLinkIntent
                    )
                }
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        com.himeeve.app.utils.PipHelper.setInPipMode(isInPictureInPictureMode)
    }
}
