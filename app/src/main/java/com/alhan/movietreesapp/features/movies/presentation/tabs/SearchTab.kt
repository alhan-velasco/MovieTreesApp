package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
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
    val focus = LocalFocusManager.current
    val search: (String) -> Unit = { q ->
        focus.clearFocus()
        onSearchExact(q)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Buscar", style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
                SpotlightField(
                    query = state.searchQuery,
                    placeholder = "Título exacto · ${state.engineCount} motores",
                    enabled = !state.isLoading,
                    onQueryChange = onQueryChange,
                    onSearch = { search(state.searchQuery) }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChipRow {
                    SearchFilterMode.entries.forEach { mode ->
                        CineFilterChip(
                            label = mode.label,
                            selected = state.searchFilterMode == mode,
                            onClick = { onFilterModeChange(mode) }
                        )
                    }
                }
                when (state.searchFilterMode) {
                    SearchFilterMode.EXACT_TITLE -> ChipRow {
                        QuickSampleTitles.forEach { sample ->
                            CineFilterChip(
                                label = sample,
                                selected = state.searchQuery.equals(sample, ignoreCase = true),
                                accentColor = CineBlue,
                                onClick = {
                                    onQueryChange(sample)
                                    search(sample)
                                }
                            )
                        }
                    }
                    SearchFilterMode.GENRE -> ChipRow {
                        state.availableGenres.forEach { genre ->
                            CineFilterChip(
                                label = genre,
                                selected = state.selectedGenreFilter == genre,
                                accentColor = CineOrange,
                                onClick = { onSelectGenre(genre) }
                            )
                        }
                    }
                    SearchFilterMode.YEAR -> ChipRow {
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

        if (state.searchFilterMode == SearchFilterMode.EXACT_TITLE && state.searchMetrics.isNotEmpty()) {
            item {
                val movie = state.searchResult
                if (movie != null) {
                    HeroResult(
                        movie = movie,
                        onOpen = { onMovieClick(movie) },
                        onAddToWatchlist = { onAddToWatchlist(movie) },
                        onLog = { onLogToDiary(movie, movie.starRating) },
                        onDelete = { onDeleteMovie(movie.title) }
                    )
                } else {
                    CineCard(spacing = 6.dp) {
                        Text("Sin resultados", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
                        Text(
                            "Ningún motor encontró \"${state.searchQuery}\". La búsqueda es por título exacto (sin distinguir mayúsculas).",
                            style = MaterialTheme.typography.bodySmall,
                            color = CineTextSecondary
                        )
                    }
                }
            }
            item {
                LiveBenchmarkCard(
                    state = state,
                    onToggle = onToggleTelemetry
                )
            }
        }

        if (state.searchFilterMode != SearchFilterMode.EXACT_TITLE) {
            item {
                val label = if (state.searchFilterMode == SearchFilterMode.GENRE) state.selectedGenreFilter else "${state.selectedYearFilter}"
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = CineTextPrimary, modifier = Modifier.weight(1f))
                    Text("${state.filteredBrowseMovies.size} títulos", style = CineType.monoSmall)
                }
            }
            val rows = state.filteredBrowseMovies.chunked(3)
            itemsIndexed(rows, key = { index, _ -> "browse_$index" }) { _, rowMovies ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                    repeat(3 - rowMovies.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun SpotlightField(
    query: String,
    placeholder: String,
    enabled: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder, color = CineTextMuted) },
        leadingIcon = {
            Icon(CineIcons.Search, contentDescription = null, tint = CineTextSecondary, modifier = Modifier.size(20.dp))
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(CineIcons.Close, contentDescription = "Borrar texto", tint = CineTextMuted, modifier = Modifier.size(18.dp))
                }
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = CardShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { if (enabled) onSearch() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = CineSurface,
            unfocusedContainerColor = CineSurface,
            disabledContainerColor = CineSurface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = CineTextPrimary,
            unfocusedTextColor = CineTextPrimary,
            cursorColor = CineGreen
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CineBorder, CardShape)
    )
}

@Composable
private fun HeroResult(
    movie: Movie,
    onOpen: () -> Unit,
    onAddToWatchlist: () -> Unit,
    onLog: () -> Unit,
    onDelete: () -> Unit
) {
    CineCard(contentPadding = 16.dp, onClick = onOpen) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MoviePosterCard(movie = movie, width = 96.dp, compact = true, showTitle = false)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "ENCONTRADA",
                    style = CineType.overline.copy(color = CineGreen)
                )
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = CineTextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (movie.releaseYear > 0) append("${movie.releaseYear} · ")
                        append(movie.genres.ifEmpty { listOf("Drama") }.take(2).joinToString(" / "))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = CineTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("★ ${String.format(Locale.US, "%.1f", movie.starRating)}", style = CineType.mono.copy(color = CineGreen))
                    Text("pop ${String.format(Locale.US, "%.0f", movie.popularity)}", style = CineType.monoSmall)
                }
            }
        }
        HairlineDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                TextAction("+ Watchlist", onAddToWatchlist, color = CineBlue)
                TextAction("Registrar vista", onLog, color = CineGreen)
            }
            TextAction("Eliminar", onDelete, color = CineRed)
        }
    }
}

@Composable
private fun LiveBenchmarkCard(state: MovieUiState, onToggle: () -> Unit) {
    val metrics = state.searchMetrics
    val fastest = metrics.first()
    val slowest = metrics.firstOrNull { it.engineId == EngineId.RAW_LIST } ?: metrics.last()
    val chevron by animateFloatAsState(if (state.isTelemetryExpanded) 180f else 0f, label = "chevron")

    CineCard(spacing = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Benchmark en vivo", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
                Text(
                    text = "${engineShortTag(fastest.engineId)} ${formatSteps(fastest.steps, fastest.stepsMeasured)} · " +
                        "${engineShortTag(slowest.engineId)} ${formatSteps(slowest.steps, slowest.stepsMeasured)}",
                    style = CineType.monoSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text("${metrics.size} motores", style = CineType.monoSmall)
            Spacer(Modifier.width(6.dp))
            Icon(
                CineIcons.ChevronDown,
                contentDescription = if (state.isTelemetryExpanded) "Ocultar detalle" else "Ver detalle",
                tint = CineTextSecondary,
                modifier = Modifier.size(18.dp).rotate(chevron)
            )
        }
        AnimatedVisibility(visible = state.isTelemetryExpanded) {
            TelemetrySearchBars(metrics = metrics)
        }
    }
}
