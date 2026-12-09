package com.alhan.movietreesapp.features.movies.data

import com.alhan.movietreesapp.core.data.CsvDataSource
import com.alhan.movietreesapp.features.movies.domain.catalog.MovieCatalog
import com.alhan.movietreesapp.features.movies.domain.repository.MovieLoadResult
import com.alhan.movietreesapp.features.movies.domain.repository.MovieRepository

class MovieRepositoryImpl(
    private val csvDataSource: CsvDataSource
) : MovieRepository {

    override fun loadMovies(): MovieLoadResult {
        val raw = csvDataSource.readMovies()
        return MovieLoadResult(
            movies = MovieCatalog.deduplicateByTitle(raw),
            rawRows = raw.size
        )
    }
}
