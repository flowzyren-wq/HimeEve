package com.himeeve.app.repository

import com.himeeve.app.models.Genre

class GenreRepository : BaseRepository() {

    suspend fun getGenres(): List<Genre> = CURATED_GENRES

    companion object {
        val CURATED_GENRES: List<Genre> = listOf(
            Genre(101, "Anime"),
            Genre(103, "Film"),
            Genre(102, "Tokusatsu"),
            Genre(104, "Sains & NASA"),
            Genre(105, "Film Noir"),
            Genre(7, "Sci-Fi"),
            Genre(107, "Horor"),
            Genre(4, "Komedi"),
            Genre(8, "Misteri"),
            Genre(106, "Western"),
            Genre(108, "Dokumenter"),
            Genre(109, "Klasik Bisu"),
            Genre(110, "Live TV"),
            Genre(111, "YouTube Resmi"),
            Genre(3, "Animasi")
        )

        fun titleForId(genreId: Int): String? =
            CURATED_GENRES.firstOrNull { it.id == genreId }?.title
    }
}
