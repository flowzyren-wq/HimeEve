package com.himeeve.app.repository

import com.himeeve.app.models.Genre

class GenreRepository : BaseRepository() {

    suspend fun getGenres(): List<Genre> = CURATED_GENRES

    companion object {
        val CURATED_GENRES: List<Genre> = listOf(
            Genre(101, "Anime"),
            Genre(104, "Donghua"),
            Genre(103, "Film"),
            Genre(102, "Tokusatsu"),
            Genre(1, "Aksi"),
            Genre(2, "Petualangan"),
            Genre(4, "Komedi"),
            Genre(5, "Drama"),
            Genre(6, "Fantasi"),
            Genre(7, "Sci-Fi"),
            Genre(8, "Misteri"),
            Genre(9, "Romansa"),
            Genre(107, "Horor")
        )

        fun titleForId(genreId: Int): String? =
            CURATED_GENRES.firstOrNull { it.id == genreId }?.title
    }
}
