package com.alhan.movietreesapp.features.movies.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CineSurface,
        contentColor = CineTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MoviePosterCard(movie = movie, width = 104.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = movie.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = CineTextPrimary
                    )
                    Text(
                        text = buildString {
                            if (movie.releaseYear > 0) append("${movie.releaseYear} · ")
                            append(movie.genres.ifEmpty { listOf("Drama") }.take(3).joinToString(" · "))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CineGreen.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "★ ${String.format(Locale.US, "%.1f", movie.starRating)} / 5",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CineGreen
                            )
                        }
                        Text(
                            text = "Pop ${String.format(Locale.US, "%.0f", movie.popularity)} · ${movie.voteCount} votos",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = CineTextMuted
                        )
                    }
                }
            }

            if (movie.overview.isNotBlank()) {
                Text(
                    text = movie.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CineTextSecondary
                )
            }

            // Star Rating Logger -> Pushes to Diary LIFO Stack
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CineSurfaceElevated)
                    .border(1.dp, CineBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val snappedStars = (userRating * 2f).roundToInt() / 2.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calificar y registrar vista (Pila LIFO)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CineTextPrimary
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", snappedStars)} ★",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CineGreen
                    )
                }
                Slider(
                    value = userRating,
                    onValueChange = { userRating = it },
                    valueRange = 0.5f..5.0f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = CineGreen,
                        activeTrackColor = CineGreen,
                        inactiveTrackColor = CineBorder
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onLogToDiary(movie, snappedStars)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CineGreen,
                            contentColor = CineBackground
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Log Vista (Push)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onAddToWatchlist(movie) },
                        enabled = !isInWatchlist,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isInWatchlist) "En Watchlist" else "+ Watchlist (FIFO)")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onToggleFavorite(movie) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isFavorite) "Quitar Favorita" else "★ Fijar Favorita")
                    }
                    OutlinedButton(
                        onClick = { onDeleteMovie(movie.title) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CineRed),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Eliminar RAM")
                    }
                }
            }

            // Live 6-engine telemetry for this inspection
            val matchingMetrics = searchMetrics.takeIf {
                it.any { m -> m.foundMovie?.id == movie.id }
            }.orEmpty()

            if (matchingMetrics.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CineBackground)
                        .border(1.dp, CineBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CineSectionHeader(
                        title = "Telemetría de consulta (${matchingMetrics.size} motores)",
                        badge = "${matchingMetrics.first().steps} pasos mín."
                    )
                    TelemetrySearchBars(metrics = matchingMetrics)
                }
            }
        }
    }
}
