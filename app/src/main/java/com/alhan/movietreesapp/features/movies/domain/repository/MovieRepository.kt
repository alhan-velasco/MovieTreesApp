package com.alhan.movietreesapp.features.movies.domain.repository

import com.alhan.movietreesapp.features.movies.domain.model.Movie

interface MovieRepository {
    fun loadMoviesFromCsv(): List<Movie>
}
