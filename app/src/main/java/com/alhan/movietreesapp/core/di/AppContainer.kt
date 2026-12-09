package com.alhan.movietreesapp.core.di

import android.content.Context
import com.alhan.movietreesapp.core.data.CsvDataSource
import com.alhan.movietreesapp.features.movies.data.MovieRepositoryImpl
import com.alhan.movietreesapp.features.movies.domain.engine.CustomHashTableEngine
import com.alhan.movietreesapp.features.movies.domain.engine.LinearListEngine
import com.alhan.movietreesapp.features.movies.domain.engine.MovieBenchmarkEngine
import com.alhan.movietreesapp.features.movies.domain.engine.NativeHashMapEngine
import com.alhan.movietreesapp.features.movies.domain.engine.SearchEngineStrategy
import com.alhan.movietreesapp.features.movies.domain.engine.TreeEngine
import com.alhan.movietreesapp.features.movies.domain.model.TreeMode
import com.alhan.movietreesapp.features.movies.domain.repository.MovieRepository

class AppContainer(context: Context) {
    private val csvDataSource = CsvDataSource(context)
    val movieRepository: MovieRepository = MovieRepositoryImpl(csvDataSource)

    private val searchEngines: List<SearchEngineStrategy> = listOf(
        CustomHashTableEngine(),
        NativeHashMapEngine(),
        TreeEngine(TreeMode.ORDERED),
        LinearListEngine(),
        TreeEngine(TreeMode.STACK),
        TreeEngine(TreeMode.QUEUE)
    )

    val benchmarkEngine: MovieBenchmarkEngine = MovieBenchmarkEngine(searchEngines)
}
