package com.himeeve.app.providers.engine

import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.providers.ProviderConfig
import com.himeeve.app.providers.ProviderManager
import kotlinx.coroutines.flow.Flow

/**
 * Clean Architecture boundary for HimeEve's scraping & stream resolution engine.
 *
 * UI and ViewModel layers depend only on this contract, allowing the current
 * [KotlinCoroutinesScraperEngine] (Kotlin Coroutines + OkHttp HTTP/2 + Parallel Racing)
 * to be swapped cleanly with a native Rust Core (via UniFFI / JNI) without touching Compose UI.
 */
interface ScraperEngine {
    val engineName: String
    val isNativeAccelerated: Boolean

    fun searchStreaming(query: String): Flow<List<Movie>>
    suspend fun resolveSources(numericId: Int): List<Source>
    suspend fun fetchFromConfig(
        config: ProviderConfig,
        page: Int,
        category: String,
        badge: com.himeeve.app.models.Genre
    ): List<Movie>
}

object KotlinCoroutinesScraperEngine : ScraperEngine {
    override val engineName: String = "Kotlin Coroutines + OkHttp HTTP/2"
    override val isNativeAccelerated: Boolean = false

    override fun searchStreaming(query: String): Flow<List<Movie>> =
        ProviderManager.searchStreaming(query)

    override suspend fun resolveSources(numericId: Int): List<Source> =
        ProviderManager.resolveSources(numericId)

    override suspend fun fetchFromConfig(
        config: ProviderConfig,
        page: Int,
        category: String,
        badge: com.himeeve.app.models.Genre
    ): List<Movie> = ProviderManager.fetchFromConfig(config, page, category, badge)
}
