package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * Common Strategy contract for every in-memory data structure engine.
 * Allows the benchmark coordinator and ViewModel to swap or run engines
 * simultaneously without branching on concrete types.
 */
interface SearchEngineStrategy {
    val id: EngineId
    val displayName: String
    val searchBigO: String
    val insertBigO: String

    fun build(movies: List<Movie>)
    fun search(title: String): Pair<Movie?, Int>
    fun insert(movie: Movie): Int
    fun delete(title: String): Boolean
    fun stats(): EngineStats
    fun clear()

    fun didLastInsertRehash(): Boolean = false
}
