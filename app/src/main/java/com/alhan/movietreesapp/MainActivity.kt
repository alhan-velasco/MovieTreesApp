package com.alhan.movietreesapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.alhan.movietreesapp.core.di.AppContainer
import com.alhan.movietreesapp.features.movies.presentation.screens.MovieScreen
import com.alhan.movietreesapp.features.movies.presentation.viewmodel.MovieViewModel
import com.alhan.movietreesapp.ui.theme.MovieTreesAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#121518")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#121518"))
        )

        // ViewModelProvider conserva el mismo MovieViewModel al rotar / cambiar tema,
        // evitando volver a parsear el CSV y reconstruir los motores cada vez.
        val viewModel = ViewModelProvider(this, MovieViewModelFactory(applicationContext))[MovieViewModel::class.java]

        setContent {
            MovieTreesAppTheme {
                MovieScreen(viewModel = viewModel)
            }
        }
    }
}

private class MovieViewModelFactory(
    private val appContext: android.content.Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContainer = AppContainer(appContext)
        return MovieViewModel(
            repository = appContainer.movieRepository,
            benchmarkEngine = appContainer.benchmarkEngine,
            scalingBenchmark = appContainer.scalingBenchmark,
            libraryStore = appContainer.userLibraryStore
        ) as T
    }
}
