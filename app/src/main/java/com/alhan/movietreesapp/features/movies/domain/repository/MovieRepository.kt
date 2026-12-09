package com.alhan.movietreesapp.features.movies.domain.repository

import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * @property movies películas listas para indexar: una por título normalizado.
 * @property rawRows filas válidas leídas del CSV antes de quitar duplicados.
 */
data class MovieLoadResult(
    val movies: List<Movie>,
    val rawRows: Int
) {
    val duplicatesRemoved: Int get() = rawRows - movies.size
}

interface MovieRepository {
    fun loadMovies(): MovieLoadResult
}
