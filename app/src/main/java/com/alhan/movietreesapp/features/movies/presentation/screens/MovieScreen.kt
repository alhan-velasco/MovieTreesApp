package com.alhan.movietreesapp.features.movies.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.delay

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
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(140)) },
                label = "tab_transition"
            ) { tab ->
                when (tab) {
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

            StatusToast(
                message = state.operationMessage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            )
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

/** Aviso flotante y discreto con el último mensaje de operación; se oculta solo. */
@Composable
private fun StatusToast(message: String, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(message) {
        if (message.isBlank()) return@LaunchedEffect
        shown = message
        visible = true
        delay(2_800)
        visible = false
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 2 },
        modifier = modifier
    ) {
        Text(
            text = shown,
            style = MaterialTheme.typography.bodySmall,
            color = CineTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(CineSurfaceElevated)
                .border(1.dp, CineBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 11.dp)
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
            .background(CineBackground)
            .navigationBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(CineBorder.copy(alpha = 0.5f)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavIcon(CineIcons.Films, "Películas", activeTab == CineTab.FILMS, { onSelectTab(CineTab.FILMS) }, Modifier.weight(1f))
            NavIcon(CineIcons.Search, "Buscar", activeTab == CineTab.SEARCH, { onSelectTab(CineTab.SEARCH) }, Modifier.weight(1f))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(CineGreen)
                        .clickable(role = Role.Button) { onSelectTab(CineTab.ADD) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(CineIcons.Add, contentDescription = "Agregar película", tint = CineBackground, modifier = Modifier.size(20.dp))
                }
            }
            NavIcon(CineIcons.Bolt, "Laboratorio", activeTab == CineTab.LAB, { onSelectTab(CineTab.LAB) }, Modifier.weight(1f))
            NavIcon(CineIcons.Profile, "Perfil", activeTab == CineTab.PROFILE, { onSelectTab(CineTab.PROFILE) }, Modifier.weight(1f))
        }
    }
}

/** Ícono sin etiqueta; el activo se marca con color y un punto debajo. */
@Composable
private fun NavIcon(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(if (selected) CineTextPrimary else CineTextMuted, tween(200), label = "nav_tint")
    val dot by animateDpAsState(if (selected) 4.dp else 0.dp, tween(200), label = "nav_dot")
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Box(Modifier.size(dot).clip(CircleShape).background(CineGreen))
    }
}
