package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.presentation.components.*
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale

private const val IN_ORDER = "IN_ORDER"
private const val PAGE = 30
private const val GRID_COLUMNS = 3

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilmsTab(
    state: MovieUiState,
    onSelectSortAlgorithm: (SortAlgorithm) -> Unit,
    onSelectSortCriterion: (SortCriterion) -> Unit,
    onMovieClick: (Movie) -> Unit,
    modifier: Modifier = Modifier
) {
    // Fuente del catálogo: recorrido in-order del BST o uno de los algoritmos de ordenamiento.
    var mode by rememberSaveable { mutableStateOf(state.activeSortAlgorithm.name) }
    var visible by rememberSaveable(mode, state.activeSortCriterion) { mutableIntStateOf(PAGE) }

    val sortResult = state.lastSortResult
    val catalog: List<Movie> = when {
        mode == IN_ORDER -> state.inOrderMovies
        sortResult != null && sortResult.algorithm.name == mode -> sortResult.sortedMovies
        else -> emptyList()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground),
        contentPadding = PaddingValues(top = 20.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CineBenchBrandMark()
                    Text(
                        text = "${String.format(Locale.US, "%,d", state.totalLoaded)} films",
                        style = CineType.monoSmall
                    )
                }
                if (state.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(50)),
                        color = CineGreen,
                        trackColor = CineSurfaceElevated
                    )
                }
            }
        }

        if (state.topPopularMovies.isNotEmpty()) {
            item { PosterRail("Populares", state.topPopularMovies, 136, onMovieClick) }
        }
        if (state.recentMovies.isNotEmpty()) {
            item { PosterRail("Estrenos recientes", state.recentMovies, 112, onMovieClick) }
        }

        stickyHeader {
            CatalogControls(
                state = state,
                mode = mode,
                onModeChange = { newMode ->
                    mode = newMode
                    SortAlgorithm.entries.firstOrNull { it.name == newMode }?.let(onSelectSortAlgorithm)
                },
                onSelectCriterion = onSelectSortCriterion
            )
        }

        val rows = catalog.take(visible).chunked(GRID_COLUMNS)
        itemsIndexed(rows, key = { index, _ -> "grid_${mode}_$index" }) { _, rowMovies ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowMovies.forEach { movie ->
                    MoviePosterCard(
                        movie = movie,
                        width = null,
                        compact = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onMovieClick(movie) }
                    )
                }
                repeat(GRID_COLUMNS - rowMovies.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        if (catalog.size > visible) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GhostButton(
                        text = "Mostrar más · ${String.format(Locale.US, "%,d", catalog.size - visible)} restantes",
                        onClick = { visible += PAGE }
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterRail(
    title: String,
    movies: List<Movie>,
    widthDp: Int,
    onMovieClick: (Movie) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CineTextPrimary,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(movies, key = { index, m -> "${title}_${index}_${m.id}" }) { _, movie ->
                MoviePosterCard(movie = movie, width = widthDp.dp, onClick = { onMovieClick(movie) })
            }
        }
    }
}

/** Fila fija al hacer scroll: modo de orden, criterio y una píldora con el costo medido. */
@Composable
private fun CatalogControls(
    state: MovieUiState,
    mode: String,
    onModeChange: (String) -> Unit,
    onSelectCriterion: (SortCriterion) -> Unit
) {
    val isInOrder = mode == IN_ORDER
    val result = state.lastSortResult?.takeIf { it.algorithm.name == mode }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CineBackground)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Catálogo", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CineFilterChip(label = "In-Order", selected = isInOrder, onClick = { onModeChange(IN_ORDER) })
            SortAlgorithm.entries.forEach { algo ->
                CineFilterChip(
                    label = algo.displayName,
                    selected = mode == algo.name,
                    onClick = { onModeChange(algo.name) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isInOrder) {
                Text("A–Z · recorrido del BST, sin ordenar", style = MaterialTheme.typography.bodySmall, color = CineTextSecondary)
            } else {
                CriterionSelector(state.activeSortCriterion, enabled = !state.isSorting, onSelect = onSelectCriterion)
            }

            when {
                isInOrder -> MetricPill(formatDurationNs(state.inOrderTimeNs))
                state.isSorting || result == null -> MetricPill("ordenando…", accent = CineTextMuted)
                else -> MetricPill(
                    "${formatDurationMs(result.timeMs)} · ${formatCount(result.comparisons)} comp.",
                    accent = if (result.algorithm == SortAlgorithm.INSERTION_SORT) CineOrange else CineGreen
                )
            }
        }
    }
}

@Composable
private fun CriterionSelector(
    current: SortCriterion,
    enabled: Boolean,
    onSelect: (SortCriterion) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = enabled, role = Role.DropdownList) { open = true }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Por ", style = MaterialTheme.typography.bodySmall, color = CineTextSecondary)
            Text(current.displayName, style = MaterialTheme.typography.bodySmall, color = CineTextPrimary)
            Icon(CineIcons.ChevronDown, contentDescription = "Cambiar criterio", tint = CineTextSecondary, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = CineSurfaceElevated
        ) {
            SortCriterion.entries.forEach { criterion ->
                DropdownMenuItem(
                    text = {
                        Text(
                            criterion.displayName,
                            color = if (criterion == current) CineGreen else CineTextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        open = false
                        onSelect(criterion)
                    }
                )
            }
        }
    }
}
