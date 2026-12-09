package com.alhan.movietreesapp

import com.alhan.movietreesapp.features.movies.domain.engine.AvlTreeEngine
import com.alhan.movietreesapp.features.movies.domain.engine.CustomHashTableEngine
import com.alhan.movietreesapp.features.movies.domain.engine.LinearListEngine
import com.alhan.movietreesapp.features.movies.domain.engine.NativeHashMapEngine
import com.alhan.movietreesapp.features.movies.domain.engine.SearchEngineStrategy
import com.alhan.movietreesapp.features.movies.domain.engine.TreeEngine
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.TreeMode

/** Fixtures compartidas por los tests. */
object TestMovies {

    fun movie(id: Long, title: String, popularity: Double = id.toDouble()): Movie =
        Movie(id, title, popularity, 7.0, 10, "2020-01-01")

    fun sample(): List<Movie> = listOf(
        Movie(1L, "Inception", 80.0, 8.8, 1000, "2010-07-16"),
        Movie(2L, "Avatar", 90.0, 7.6, 2000, "2009-12-18"),
        Movie(3L, "Matrix", 75.0, 8.7, 1500, "1999-03-31"),
        Movie(4L, "Interstellar", 85.0, 8.6, 1800, "2014-11-07"),
        Movie(5L, "Dune", 88.0, 8.1, 1200, "2021-10-22"),
        Movie(6L, "Zoolander", 50.0, 6.5, 500, "2001-09-28")
    )

    /** N películas con títulos únicos "Movie 0001".."Movie N", en orden ascendente. */
    fun sequential(n: Int): List<Movie> =
        (1..n).map { movie(it.toLong(), "Movie ${it.toString().padStart(4, '0')}") }

    val engineFactories: List<() -> SearchEngineStrategy> = listOf(
        ::CustomHashTableEngine,
        ::NativeHashMapEngine,
        { TreeEngine(TreeMode.ORDERED) },
        ::AvlTreeEngine,
        { TreeEngine(TreeMode.STACK) },
        { TreeEngine(TreeMode.QUEUE) },
        ::LinearListEngine
    )
}
