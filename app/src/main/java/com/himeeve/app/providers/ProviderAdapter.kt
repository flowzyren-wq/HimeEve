package com.himeeve.app.providers

import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source

/**
 * Modular contract implemented by every video provider backend in HimeEve.
 *
 * Adding a new backend means adding one class implementing [ProviderAdapter] and registering
 * it in [ProviderManager] — or adding a `custom_json` entry remotely in
 * `himeeve-providers/manifest.json` with zero APK rebuild required.
 */
interface ProviderAdapter {
    val sourceType: String
    fun ownsId(numericId: Int): Boolean
    suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie>
    suspend fun search(config: ProviderConfig, query: String): List<Movie>
    suspend fun resolveSources(numericId: Int): List<Source>
}
