package com.alhan.movietreesapp.core.di

import android.content.Context
import com.alhan.movietreesapp.core.data.CsvDataSource
import com.alhan.movietreesapp.features.movies.data.MovieRepositoryImpl
import com.alhan.movietreesapp.features.movies.data.SharedPrefsUserLibraryStore
import com.alhan.movietreesapp.features.movies.domain.engine.AvlTreeEngine
import com.alhan.movietreesapp.features.movies.domain.engine.CustomHashTableEngine
import com.alhan.movietreesapp.features.movies.domain.engine.LinearListEngine
import com.alhan.movietreesapp.features.movies.domain.engine.MovieBenchmarkEngine
import com.alhan.movietreesapp.features.movies.domain.engine.NativeHashMapEngine
import com.alhan.movietreesapp.features.movies.domain.engine.ScalingBenchmark
import com.alhan.movietreesapp.features.movies.domain.engine.SearchEngineStrategy
import com.alhan.movietreesapp.features.movies.domain.engine.TreeEngine
import com.alhan.movietreesapp.features.movies.domain.library.UserLibraryStore
import com.alhan.movietreesapp.features.movies.domain.model.TreeMode
import com.alhan.movietreesapp.features.movies.domain.repository.MovieRepository

class AppContainer(context: Context) {
    private val csvDataSource = CsvDataSource(context)
    val movieRepository: MovieRepository = MovieRepositoryImpl(csvDataSource)
    val userLibraryStore: UserLibraryStore = SharedPrefsUserLibraryStore(context)

    /**
     * Fábricas de motores: el benchmark principal usa una instancia de cada una, y el
     * benchmark de crecimiento crea instancias nuevas por cada tamaño N.
     */
    private val engineFactories: List<() -> SearchEngineStrategy> = listOf(
        ::CustomHashTableEngine,
        ::NativeHashMapEngine,
        { TreeEngine(TreeMode.ORDERED) },
        ::AvlTreeEngine,
        { TreeEngine(TreeMode.STACK) },
        { TreeEngine(TreeMode.QUEUE) },
        ::LinearListEngine
    )

    val benchmarkEngine: MovieBenchmarkEngine = MovieBenchmarkEngine(engineFactories.map { it() })
    val scalingBenchmark: ScalingBenchmark = ScalingBenchmark(engineFactories)
}
