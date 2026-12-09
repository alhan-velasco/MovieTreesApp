package com.alhan.movietreesapp.features.movies.domain.model

import kotlin.math.roundToInt

data class Movie(
    val id: Long,
    val title: String,
    val popularity: Double,
    val voteAverage: Double,
    val voteCount: Int,
    val releaseDate: String,
    val overview: String = "",
    val originalLanguage: String = "en",
    val genreIds: List<Int> = emptyList(),
    val genres: List<String> = genreIds.mapNotNull { TMDB_GENRES[it] },
    val posterUrl: String? = null
) {
    val titleKey: String = normalize(title)

    val releaseYear: Int
        get() = releaseDate.take(4).toIntOrNull() ?: 0

    val primaryGenre: String
        get() = genres.firstOrNull() ?: "Drama"

    val starRating: Double
        get() {
            val raw = (voteAverage / 2.0).coerceIn(0.5, 5.0)
            return (raw * 2.0).roundToInt() / 2.0
        }

    companion object {
        fun normalize(title: String): String = title.trim().lowercase()

        val TMDB_GENRES: Map<Int, String> = mapOf(
            28 to "Action",
            12 to "Adventure",
            16 to "Animation",
            35 to "Comedy",
            80 to "Crime",
            99 to "Documentary",
            18 to "Drama",
            10751 to "Family",
            14 to "Fantasy",
            36 to "History",
            27 to "Horror",
            10402 to "Music",
            9648 to "Mystery",
            10749 to "Romance",
            878 to "Sci-Fi",
            10770 to "TV Movie",
            53 to "Thriller",
            10752 to "War",
            37 to "Western"
        )

        val ALL_GENRE_NAMES: List<String> = TMDB_GENRES.values.sorted()

        fun genreIdForName(name: String): Int? =
            TMDB_GENRES.entries.firstOrNull { it.value.equals(name, ignoreCase = true) }?.key
    }
}
