package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.presentation.components.*
import com.alhan.movietreesapp.features.movies.presentation.state.DiaryEntry
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale

@Composable
fun ProfileTab(
    state: MovieUiState,
    onWatchNextQueue: () -> Unit,
    onPopLastDiary: () -> Unit,
    onMovieClick: (Movie) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Profile Header (velasco04)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CineSurface)
                    .border(1.dp, CineBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(CineGreen.copy(alpha = 0.2f))
                            .border(2.dp, CineGreen, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "V4",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CineGreen
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "velasco04",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CineTextPrimary
                        )
                        Text(
                            text = "CineBench Member · Estructuras de Datos 9°",
                            style = MaterialTheme.typography.bodySmall,
                            color = CineTextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileStatBox("Diary (LIFO)", "${state.diaryEntries.size}", CineGreen, Modifier.weight(1f))
                    ProfileStatBox("Watchlist (FIFO)", "${state.watchlistMovies.size}", CineBlue, Modifier.weight(1f))
                    ProfileStatBox("Favoritas", "${state.favoriteMovies.size}", CineOrange, Modifier.weight(1f))
                }
            }
        }

        // 4 Favorite Films Grid (Letterboxd style)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CineSectionHeader(
                    title = "Favorite Films",
                    badge = "${state.favoriteMovies.size} / 4",
                    badgeColor = CineOrange
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.favoriteMovies.take(4).forEach { movie ->
                        MoviePosterCard(
                            movie = movie,
                            width = null,
                            compact = true,
                            badgeText = "FAV",
                            modifier = Modifier.weight(1f),
                            onClick = { onMovieClick(movie) }
                        )
                    }
                    repeat((4 - state.favoriteMovies.size).coerceAtLeast(0)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CineSurface)
                                .border(1.dp, CineBorder, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", color = CineTextMuted)
                        }
                    }
                }
            }
        }

        // Star Rating Distribution Histogram (Letterboxd style)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineSurface)
                    .border(1.dp, CineBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CineSectionHeader(
                    title = "Ratings Distribution",
                    badge = "${state.diaryEntries.size} logs",
                    badgeColor = CineGreen
                )
                RatingsHistogram(distribution = state.starDistribution)
            }
        }

        // Watchlist (Real FIFO Queue)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineSurface)
                    .border(1.dp, CineBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CineSectionHeader(
                    title = "Watchlist · Cola Real (FIFO)",
                    badge = "Front → Rear (${state.watchlistMovies.size})",
                    badgeColor = CineBlue
                )

                val nextUp = state.watchlistMovies.firstOrNull()
                if (nextUp != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CineSurfaceElevated)
                            .clickable { onMovieClick(nextUp) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MoviePosterCard(movie = nextUp, width = 56.dp, compact = true, badgeText = "NEXT")
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SIGUIENTE SUGERIDA (PEEK)",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = CineBlue
                            )
                            Text(
                                text = nextUp.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CineTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${nextUp.releaseYear} · ${nextUp.primaryGenre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CineTextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onWatchNextQueue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CineBlue,
                            contentColor = CineBackground
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ver ahora (Dequeue FIFO → Diary)", fontWeight = FontWeight.ExtraBold)
                    }

                    if (state.watchlistMovies.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(state.watchlistMovies, key = { idx, m -> "q_${idx}_${m.id}" }) { index, movie ->
                                MoviePosterCard(
                                    movie = movie,
                                    width = 84.dp,
                                    compact = true,
                                    badgeText = if (index == 0) "FRONT" else "#${index + 1}",
                                    onClick = { onMovieClick(movie) }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Cola FIFO vacía. Toca cualquier película y selecciona '+ Watchlist'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextMuted
                    )
                }
            }
        }

        // Diary / Recent History (Real LIFO Stack)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineSurface)
                    .border(1.dp, CineGreen.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CineSectionHeader(
                        title = "Diary · Pila Real (LIFO)",
                        badge = "Top (${state.diaryEntries.size})",
                        badgeColor = CineGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (state.diaryEntries.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onPopLastDiary,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CineOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Deshacer última entrada (Pop LIFO)", fontWeight = FontWeight.Bold)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.diaryEntries.take(8).forEachIndexed { idx, entry ->
                            DiaryStackRow(
                                entry = entry,
                                isTop = idx == 0,
                                onClick = { onMovieClick(entry.movie) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Pila LIFO vacía. Consulta o registra una película para apilarla.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatBox(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CineSurfaceElevated)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = CineTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun RatingsHistogram(distribution: Map<Double, Int>) {
    val buckets = listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0)
    val maxCount = (distribution.values.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEach { star ->
                val count = distribution[star] ?: 0
                val ratio = if (count == 0) 0.08f else (count.toFloat() / maxCount).coerceIn(0.15f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (count > 0) {
                        Text(
                            text = "$count",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CineTextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(ratio)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(if (count > 0) CineGreen else CineSurfaceElevated)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0.5★", fontSize = 10.sp, color = CineGreen, fontFamily = FontFamily.Monospace)
            Text("2.5★", fontSize = 10.sp, color = CineTextMuted, fontFamily = FontFamily.Monospace)
            Text("5.0★", fontSize = 10.sp, color = CineGreen, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun DiaryStackRow(
    entry: DiaryEntry,
    isTop: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isTop) CineGreen.copy(alpha = 0.12f) else CineSurfaceElevated)
            .border(
                1.dp,
                if (isTop) CineGreen.copy(alpha = 0.5f) else CineBorder.copy(alpha = 0.5f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isTop) {
                    Text(
                        text = "TOP (PEEK)",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = CineGreen
                    )
                }
                Text(
                    text = entry.actionLabel,
                    fontSize = 10.sp,
                    color = CineTextMuted
                )
            }
            Text(
                text = entry.movie.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = CineTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${String.format(Locale.US, "%.1f", entry.userStars)} ★",
            style = MaterialTheme.typography.labelLarge,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = CineGreen
        )
    }
}
