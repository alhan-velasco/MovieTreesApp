package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.presentation.components.*
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.features.movies.presentation.state.SearchFilterMode
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale

private val QuickSampleTitles = listOf(
    "UNABOMBER",
    "Resident Evil",
    "Toy Story 5",
    "The Odyssey",
    "Backrooms",
    "Obsession"
)

@Composable
fun SearchTab(
    state: MovieUiState,
    onQueryChange: (String) -> Unit,
    onSearchExact: (String) -> Unit,
    onFilterModeChange: (SearchFilterMode) -> Unit,
    onSelectGenre: (String) -> Unit,
    onSelectYear: (Int) -> Unit,
    onToggleTelemetry: () -> Unit,
    onAddToWatchlist: (Movie) -> Unit,
    onLogToDiary: (Movie, Double) -> Unit,
    onDeleteMovie: (String) -> Unit,
    onMovieClick: (Movie) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Search Input Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Search & Benchmark",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = CineTextPrimary
                )
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Buscar título exacto en ${state.engineCount} motores...") },
                    leadingIcon = {
                        Icon(
                            imageVector = CineIcons.Search,
                            contentDescription = null,
                            tint = CineTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchExact(state.searchQuery) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CineSurface,
                        unfocusedContainerColor = CineSurface,
                        focusedBorderColor = CineGreen,
                        unfocusedBorderColor = CineBorder,
                        focusedTextColor = CineTextPrimary,
                        unfocusedTextColor = CineTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSearchExact(state.searchQuery) },
                        enabled = !state.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CineGreen,
                            contentColor = CineBackground
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Buscar en ${state.engineCount} motores", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onDeleteMovie(state.searchQuery) },
                        enabled = !state.isLoading,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CineRed)
                    ) {
                        Text("Eliminar")
                    }
                }
            }
        }

        // Browse by filter chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "BROWSE BY",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CineTextMuted
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchFilterMode.entries.forEach { mode ->
                        CineFilterChip(
                            label = mode.label,
                            selected = state.searchFilterMode == mode,
                            accentColor = CineGreen,
                            onClick = { onFilterModeChange(mode) }
                        )
                    }
                }

                // Secondary filter chips depending on mode
                when (state.searchFilterMode) {
                    SearchFilterMode.EXACT_TITLE -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickSampleTitles.forEach { sample ->
                                CineFilterChip(
                                    label = sample,
                                    selected = state.searchQuery.equals(sample, ignoreCase = true),
                                    accentColor = CineBlue,
                                    onClick = {
                                        onQueryChange(sample)
                                        onSearchExact(sample)
                                    }
                                )
                            }
                        }
                    }

                    SearchFilterMode.GENRE -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.availableGenres.forEach { genre ->
                                CineFilterChip(
                                    label = genre,
                                    selected = state.selectedGenreFilter == genre,
                                    accentColor = CineOrange,
                                    onClick = { onSelectGenre(genre) }
                                )
                            }
                        }
                    }

                    SearchFilterMode.YEAR -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.availableYears.forEach { year ->
                                CineFilterChip(
                                    label = year.toString(),
                                    selected = state.selectedYearFilter == year,
                                    accentColor = CineBlue,
                                    onClick = { onSelectYear(year) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Found Movie Card + Collapsible 6-Engine Telemetry Pill
        if (state.searchResult != null || state.searchMetrics.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CineSurface)
                        .border(1.dp, CineBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.searchResult?.let { movie ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMovieClick(movie) },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MoviePosterCard(movie = movie, width = 84.dp, compact = true)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = movie.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CineTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${movie.releaseYear} · ${movie.genres.ifEmpty { listOf("Drama") }.take(2).joinToString(" / ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CineTextSecondary
                                )
                                Text(
                                    text = "★ ${String.format(Locale.US, "%.1f", movie.starRating)} · Pop ${String.format(Locale.US, "%.0f", movie.popularity)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CineGreen
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { onAddToWatchlist(movie) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text("+ Watchlist", color = CineBlue, style = MaterialTheme.typography.labelMedium)
                                    }
                                    TextButton(
                                        onClick = { onLogToDiary(movie, movie.starRating) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text("Log Vista", color = CineGreen, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    } ?: run {
                        Text(
                            text = state.operationMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CineRed
                        )
                    }

                    // Collapsible Telemetry Pill
                    if (state.searchMetrics.isNotEmpty()) {
                        val fastest = state.searchMetrics.first()
                        val slowest = state.searchMetrics.firstOrNull { it.engineId == EngineId.RAW_LIST }
                            ?: state.searchMetrics.last()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CineSurfaceElevated)
                                .border(1.dp, CineGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable { onToggleTelemetry() }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "TELEMETRÍA EN VIVO (${state.searchMetrics.size} MOTORES)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CineGreen
                                    )
                                    Text(
                                        text = "${engineShortTag(fastest.engineId)}: ${fastest.steps} p / ${formatDurationNs(fastest.timeNs)} vs ${engineShortTag(slowest.engineId)}: ${slowest.steps} p / ${formatDurationNs(slowest.timeNs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = CineTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (state.isTelemetryExpanded) CineIcons.ChevronUp else CineIcons.ChevronDown,
                                    contentDescription = "Alternar telemetría",
                                    tint = CineGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedVisibility(visible = state.isTelemetryExpanded) {
                                TelemetrySearchBars(metrics = state.searchMetrics)
                            }
                        }
                    }
                }
            }
        }

        // Grid results when browsing by Genre or Year
        if (state.searchFilterMode != SearchFilterMode.EXACT_TITLE) {
            item {
                val filterLabel = if (state.searchFilterMode == SearchFilterMode.GENRE) {
                    "Género: ${state.selectedGenreFilter}"
                } else {
                    "Año: ${state.selectedYearFilter}"
                }
                CineSectionHeader(
                    title = "$filterLabel (toca para benchmark)",
                    badge = "${state.filteredBrowseMovies.size} títulos",
                    badgeColor = CineOrange
                )
            }

            val rows = state.filteredBrowseMovies.chunked(3)
            items(rows) { rowMovies ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    repeat(3 - rowMovies.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
