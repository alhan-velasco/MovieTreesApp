package com.alhan.movietreesapp.features.movies.data

import com.alhan.movietreesapp.core.data.CsvDataSource
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.repository.MovieRepository

class MovieRepositoryImpl(
    private val csvDataSource: CsvDataSource
) : MovieRepository {

    override fun loadMoviesFromCsv(): List<Movie> {
        return csvDataSource.readMovies()
    }
}
