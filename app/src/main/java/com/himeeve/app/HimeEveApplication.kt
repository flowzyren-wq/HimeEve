package com.himeeve.app

import android.app.Application
import android.app.UiModeManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Configures a shared high-performance Coil ImageLoader with bounded RAM + disk caching
 * and browser-compatible headers so portrait posters scroll smoothly and cache offline.
 */
class HimeEveApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                getSystemService(UiModeManager::class.java)
                    ?.setApplicationNightMode(UiModeManager.MODE_NIGHT_NO)
            }
        }
        runCatching {
            com.himeeve.app.utils.NewReleaseNotificationManager.schedulePeriodicCheck(this)
        }
        // Pre-warm Coil's ImageLoader and DiskCache journal on a background worker before first Compose frame.
        java.util.concurrent.Executors.newSingleThreadExecutor().execute {
            runCatching { coil.Coil.imageLoader(this) }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient(com.himeeve.app.network.HimeEveHttpClient.imageClient)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .allowHardware(true)
            .allowRgb565(true)
            .bitmapConfig(android.graphics.Bitmap.Config.RGB_565)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.28)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("himeeve_image_cache"))
                    .maxSizeBytes(256L * 1024L * 1024L)
                    .build()
            }
            .crossfade(90)
            .build()
    }
}
