package com.alhan.movietreesapp.features.movies.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alhan.movietreesapp.features.movies.domain.engine.EngineSearchMetric
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailSheet(
    movie: Movie,
    searchMetrics: List<EngineSearchMetric>,
    isFavorite: Boolean,
    isInWatchlist: Boolean,
    onDismiss: () -> Unit,
    onAddToWatchlist: (Movie) -> Unit,
    onLogToDiary: (Movie, Double) -> Unit,
    onToggleFavorite: (Movie) -> Unit,
    onDeleteMovie: (String) -> Unit
) {
    var userRating by remember(movie.id) { mutableFloatStateOf(movie.starRating.toFloat()) }
    val snappedStars = (userRating * 2f).roundToInt() / 2.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CineBackground,
        contentColor = CineTextPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle(color = CineBorder) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MoviePosterCard(movie = movie, width = 104.dp, showTitle = false)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(movie.title, style = MaterialTheme.typography.titleLarge, color = CineTextPrimary)
                    Text(
                        text = buildString {
                            if (movie.releaseYear > 0) append("${movie.releaseYear} · ")
                            append(movie.genres.ifEmpty { listOf("Drama") }.take(3).joinToString(" · "))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("★ ${String.format(Locale.US, "%.1f", movie.starRating)}", style = CineType.mono.copy(color = CineGreen))
                        Text(
                            "pop ${String.format(Locale.US, "%.0f", movie.popularity)} · ${movie.voteCount} votos",
                            style = CineType.monoSmall
                        )
                    }
                }
            }

            if (movie.overview.isNotBlank()) {
                Text(movie.overview, style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary)
            }

            CineCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tu calificación", style = MaterialTheme.typography.titleSmall, color = CineTextPrimary)
                        Text("se apila en tu Diary (LIFO)", style = MaterialTheme.typography.bodySmall, color = CineTextMuted)
                    }
                    Text("${String.format(Locale.US, "%.1f", snappedStars)} ★", style = CineType.kpiSmall.copy(color = CineGreen))
                }
                Slider(
                    value = userRating,
                    onValueChange = { userRating = it },
                    valueRange = 0.5f..5.0f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = CineGreen,
                        activeTrackColor = CineGreen,
                        inactiveTrackColor = CineSurfaceElevated,
                        activeTickColor = CineBackground.copy(alpha = 0.4f),
                        inactiveTickColor = CineBorder
                    )
                )
                PrimaryButton(
                    text = "Registrar vista",
                    onClick = {
                        onLogToDiary(movie, snappedStars)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton(
                        text = if (isInWatchlist) "En Watchlist" else "+ Watchlist",
                        onClick = { onAddToWatchlist(movie) },
                        enabled = !isInWatchlist,
                        color = CineBlue,
                        modifier = Modifier.weight(1f)
                    )
                    GhostButton(
                        text = if (isFavorite) "Quitar favorita" else "★ Favorita",
                        onClick = { onToggleFavorite(movie) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextAction("Eliminar de la RAM", { onDeleteMovie(movie.title) }, color = CineRed)
                }
            }

            val matchingMetrics = searchMetrics.takeIf { it.any { m -> m.foundMovie?.id == movie.id } }.orEmpty()
            if (matchingMetrics.isNotEmpty()) {
                CineCard(spacing = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Benchmark de esta consulta", style = MaterialTheme.typography.titleSmall, color = CineTextPrimary, modifier = Modifier.weight(1f))
                        Text("${matchingMetrics.size} motores", style = CineType.monoSmall)
                    }
                    TelemetrySearchBars(metrics = matchingMetrics)
                }
            }
        }
    }
}
