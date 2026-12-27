package com.himeeve.app.repository

import com.himeeve.app.models.Genre

class GenreRepository : BaseRepository() {

    suspend fun getGenres(): List<Genre> = CURATED_GENRES

    companion object {
        val CURATED_GENRES: List<Genre> = listOf(
            Genre(103, "Gratis · MP4"),
            Genre(104, "Open Video"),
            Genre(101, "Anime"),
            Genre(102, "Tokusatsu"),
            Genre(1, "Action"),
            Genre(2, "Adventure"),
            Genre(3, "Animation"),
            Genre(4, "Comedy"),
            Genre(5, "Drama"),
            Genre(6, "Fantasy"),
            Genre(7, "Sci-Fi"),
            Genre(8, "Thriller"),
            Genre(9, "Romance")
        )

        fun titleForId(genreId: Int): String? =
            CURATED_GENRES.firstOrNull { it.id == genreId }?.title
                ?.takeUnless { it == "Anime" || it == "Tokusatsu" || it == "Gratis · MP4" || it == "Open Video" }
    }
}
