package com.alhan.movietreesapp.features.movies.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhan.movietreesapp.features.movies.presentation.components.CineIcons
import com.alhan.movietreesapp.features.movies.presentation.components.MovieDetailSheet
import com.alhan.movietreesapp.features.movies.presentation.state.CineTab
import com.alhan.movietreesapp.features.movies.presentation.tabs.AddFilmModal
import com.alhan.movietreesapp.features.movies.presentation.tabs.FilmsTab
import com.alhan.movietreesapp.features.movies.presentation.tabs.LabTab
import com.alhan.movietreesapp.features.movies.presentation.tabs.ProfileTab
import com.alhan.movietreesapp.features.movies.presentation.tabs.SearchTab
import com.alhan.movietreesapp.features.movies.presentation.viewmodel.MovieViewModel
import com.alhan.movietreesapp.ui.theme.*

@Composable
fun MovieScreen(viewModel: MovieViewModel) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = CineBackground,
        contentColor = CineTextPrimary,
        bottomBar = {
            CineBottomBar(
                activeTab = state.activeTab,
                onSelectTab = viewModel::selectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CineBackground)
                .padding(innerPadding)
        ) {
            when (state.activeTab) {
                CineTab.FILMS -> FilmsTab(
                    state = state,
                    onSelectSortAlgorithm = { algo ->
                        viewModel.sortCatalog(algo, state.activeSortCriterion)
                    },
                    onSelectSortCriterion = { criterion ->
                        viewModel.sortCatalog(state.activeSortAlgorithm, criterion)
                    },
                    onMovieClick = viewModel::inspectMovie
                )

                CineTab.SEARCH -> SearchTab(
                    state = state,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSearchExact = { query ->
                        viewModel.searchMovie(query, pushConsultToDiary = true, openDetail = false)
                    },
                    onFilterModeChange = viewModel::setSearchFilterMode,
                    onSelectGenre = viewModel::selectGenreFilter,
                    onSelectYear = viewModel::selectYearFilter,
                    onToggleTelemetry = viewModel::toggleTelemetryExpanded,
                    onAddToWatchlist = viewModel::addToWatchlist,
                    onLogToDiary = viewModel::logMovieToDiary,
                    onDeleteMovie = viewModel::deleteMovie,
                    onMovieClick = viewModel::inspectMovie
                )

                CineTab.LAB -> LabTab(
                    state = state,
                    onRunBatch1000 = viewModel::runBatch1000,
                    onRunScaling = viewModel::runScalingBenchmark,
                    onReloadDataset = viewModel::loadDataset
                )

                CineTab.PROFILE -> ProfileTab(
                    state = state,
                    onWatchNextQueue = viewModel::watchNextFromWatchlist,
                    onPopLastDiary = viewModel::popLastFromDiary,
                    onMovieClick = viewModel::inspectMovie
                )

                CineTab.ADD -> Unit
            }
        }
    }

    if (state.isAddFilmModalOpen) {
        AddFilmModal(
            state = state,
            onDismiss = { viewModel.setAddFilmModalOpen(false) },
            onInsertFilm = { title, year, genre, rating5, overview ->
                viewModel.benchmarkInsert(
                    title = title,
                    year = year,
                    genre = genre,
                    rating5 = rating5,
                    overview = overview
                )
            },
            onRunStressTest = viewModel::runStressInsert
        )
    }

    state.selectedMovieDetail?.let { movie ->
        MovieDetailSheet(
            movie = movie,
            searchMetrics = state.searchMetrics,
            isFavorite = state.favoriteMovies.any { it.id == movie.id },
            isInWatchlist = state.watchlistMovies.any { it.id == movie.id },
            onDismiss = viewModel::dismissMovieDetail,
            onAddToWatchlist = viewModel::addToWatchlist,
            onLogToDiary = viewModel::logMovieToDiary,
            onToggleFavorite = viewModel::toggleFavorite,
            onDeleteMovie = viewModel::deleteMovie
        )
    }
}

@Composable
private fun CineBottomBar(
    activeTab: CineTab,
    onSelectTab: (CineTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CineSurface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = CineBorder.copy(alpha = 0.7f), thickness = 0.8.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = CineIcons.Films,
                label = "Films",
                selected = activeTab == CineTab.FILMS,
                onClick = { onSelectTab(CineTab.FILMS) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                icon = CineIcons.Search,
                label = "Search",
                selected = activeTab == CineTab.SEARCH,
                onClick = { onSelectTab(CineTab.SEARCH) },
                modifier = Modifier.weight(1f)
            )
            // Center '+' button styled in Letterboxd Emerald Green
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CineGreen)
                        .clickable { onSelectTab(CineTab.ADD) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CineIcons.Add,
                        contentDescription = "Add a Film",
                        tint = CineBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            BottomNavItem(
                icon = CineIcons.Bolt,
                label = "Lab ⚡",
                selected = activeTab == CineTab.LAB,
                onClick = { onSelectTab(CineTab.LAB) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                icon = CineIcons.Profile,
                label = "velasco04",
                selected = activeTab == CineTab.PROFILE,
                onClick = { onSelectTab(CineTab.PROFILE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) CineGreen else CineTextMuted
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}
