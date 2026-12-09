package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.presentation.components.*
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale

@Composable
fun FilmsTab(
    state: MovieUiState,
    onSelectSortAlgorithm: (SortAlgorithm) -> Unit,
    onSelectSortCriterion: (SortCriterion) -> Unit,
    onMovieClick: (Movie) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Header + live engine strip
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CineSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CineBenchBrandMark()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CineSurfaceElevated)
                            .border(1.dp, CineBorder, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${state.totalLoaded} films · ${state.engineCount} motores",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = CineGreen
                        )
                    }
                }
                if (state.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = CineGreen,
                        trackColor = CineSurfaceElevated
                    )
                }
                if (state.operationMessage.isNotBlank()) {
                    Text(
                        text = state.operationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextSecondary
                    )
                }
            }
        }

        // Carousel 1: Direct BST In-Order Traversal (A-Z without running any Sort algorithm)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CineSectionHeader(
                    title = "Orden Alfabético · In-Order BST",
                    badge = "${state.inOrderMovies.size} A-Z · ${formatDurationNs(state.inOrderTimeNs)}",
                    badgeColor = CineGreen
                )
                Text(
                    text = "Recorrido Izquierda → Raíz → Derecha sobre el Árbol BST ordenado (sin algoritmo de sort).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CineTextMuted
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(state.inOrderMovies, key = { index, m -> "inorder_${index}_${m.id}" }) { _, movie ->
                    MoviePosterCard(
                        movie = movie,
                        badgeText = "BST A-Z",
                        onClick = { onMovieClick(movie) }
                    )
                }
            }
        }

        // Interactive Sorting Benchmark Selector + Floating Latency Badge
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineSurface)
                    .border(1.dp, CineBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CineSectionHeader(
                    title = "Ordenamiento en Vivo (${state.totalLoaded} registros)",
                    badge = state.activeSortAlgorithm.complexityLabel,
                    badgeColor = CineOrange
                )

                // Algorithm selector
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SortAlgorithm.entries.forEach { algo ->
                        CineFilterChip(
                            label = algo.displayName,
                            selected = state.activeSortAlgorithm == algo,
                            accentColor = CineOrange,
                            onClick = { onSelectSortAlgorithm(algo) }
                        )
                    }
                }

                // Criterion selector
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SortCriterion.entries.forEach { criterion ->
                        CineFilterChip(
                            label = criterion.displayName,
                            selected = state.activeSortCriterion == criterion,
                            accentColor = CineBlue,
                            onClick = { onSelectSortCriterion(criterion) }
                        )
                    }
                }

                if (state.isSorting) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = CineOrange,
                        trackColor = CineSurfaceElevated
                    )
                }

                // Floating-style Latency Badge showing exact ms + comparisons
                state.lastSortResult?.let { sortRes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CineOrange.copy(alpha = 0.14f))
                            .border(1.dp, CineOrange.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${sortRes.algorithm.displayName} · ${sortRes.criterion.displayName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CineTextPrimary
                            )
                            Text(
                                text = "${String.format(Locale.US, "%,d", sortRes.comparisons)} comparaciones",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = CineTextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CineOrange)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = formatDurationMs(sortRes.timeMs),
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = CineBackground
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(sortRes.sortedMovies.take(25), key = { index, m -> "sorted_${index}_${m.id}" }) { _, movie ->
                            MoviePosterCard(
                                movie = movie,
                                width = 98.dp,
                                compact = true,
                                onClick = { onMovieClick(movie) }
                            )
                        }
                    }
                }
            }
        }

        // Carousel 2: Top Popularity
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                CineSectionHeader(
                    title = "Top Popularity",
                    badge = "Top ${state.topPopularMovies.size}",
                    badgeColor = CineBlue
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(state.topPopularMovies, key = { index, m -> "pop_${index}_${m.id}" }) { _, movie ->
                    MoviePosterCard(
                        movie = movie,
                        onClick = { onMovieClick(movie) }
                    )
                }
            }
        }

        // Carousel 3: Más Recientes
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                CineSectionHeader(
                    title = "Más Recientes",
                    badge = "Estrenos",
                    badgeColor = CineGreen
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(state.recentMovies, key = { index, m -> "recent_${index}_${m.id}" }) { _, movie ->
                    MoviePosterCard(
                        movie = movie,
                        onClick = { onMovieClick(movie) }
                    )
                }
            }
        }
    }
}
