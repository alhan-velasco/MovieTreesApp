package com.alhan.movietreesapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.alhan.movietreesapp.core.di.AppContainer
import com.alhan.movietreesapp.features.movies.presentation.screens.MovieScreen
import com.alhan.movietreesapp.features.movies.presentation.viewmodel.MovieViewModel
import com.alhan.movietreesapp.ui.theme.MovieTreesAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#14181C")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#1F242A"))
        )

        val appContainer = AppContainer(applicationContext)
        val viewModel = MovieViewModel(
            repository = appContainer.movieRepository,
            benchmarkEngine = appContainer.benchmarkEngine
        )

        setContent {
            MovieTreesAppTheme {
                MovieScreen(viewModel = viewModel)
            }
        }
    }
}
