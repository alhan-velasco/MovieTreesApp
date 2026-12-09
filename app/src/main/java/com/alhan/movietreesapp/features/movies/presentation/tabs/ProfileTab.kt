package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alhan.movietreesapp.features.movies.domain.library.DiaryEntry
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.presentation.components.*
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        item { ProfileHeader(state) }
        item { FavoritesSection(state, onMovieClick) }
        item { RatingsSection(state) }
        item { WatchlistSection(state, onWatchNextQueue, onMovieClick) }
        item { DiarySection(state, onPopLastDiary, onMovieClick) }
    }
}

@Composable
private fun ProfileHeader(state: MovieUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CineSurface)
                    .border(1.5.dp, CineGreen.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("V", style = MaterialTheme.typography.titleLarge, color = CineTextPrimary)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("velasco04", style = MaterialTheme.typography.headlineSmall, color = CineTextPrimary)
                Text("Estructuras de Datos · CineBench", style = MaterialTheme.typography.bodySmall, color = CineTextSecondary)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileStat("${state.diaryEntries.size}", "Diary", Modifier.weight(1f))
            VerticalHairline()
            ProfileStat("${state.watchlistMovies.size}", "Watchlist", Modifier.weight(1f))
            VerticalHairline()
            ProfileStat("${state.favoriteMovies.size}", "Favoritas", Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = CineType.kpiSmall)
        Text(label, style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
    }
}

@Composable
private fun VerticalHairline() {
    Box(Modifier.width(1.dp).fillMaxHeight().background(CineBorder))
}

@Composable
private fun SectionTitle(title: String, trailing: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            Text(trailing, style = CineType.monoSmall)
        }
        Spacer(Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
private fun FavoritesSection(state: MovieUiState, onMovieClick: (Movie) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Favoritas", "${state.favoriteMovies.size}/4")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            state.favoriteMovies.take(4).forEach { movie ->
                MoviePosterCard(
                    movie = movie,
                    width = null,
                    compact = true,
                    showMeta = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onMovieClick(movie) }
                )
            }
            repeat((4 - state.favoriteMovies.size).coerceAtLeast(0)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, CineBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", style = MaterialTheme.typography.titleLarge, color = CineTextMuted)
                }
            }
        }
    }
}

@Composable
private fun RatingsSection(state: MovieUiState) {
    val buckets = listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0)
    val maxCount = (state.starDistribution.values.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Calificaciones", "${state.diaryEntries.size} registros")
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEach { star ->
                val count = state.starDistribution[star] ?: 0
                val ratio = if (count == 0) 0.06f else (count.toFloat() / maxCount).coerceIn(0.12f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(ratio)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(if (count > 0) CineGreen.copy(alpha = 0.85f) else CineSurfaceElevated)
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("½★", style = CineType.monoSmall)
            Text("★★★★★", style = CineType.monoSmall)
        }
    }
}

@Composable
private fun WatchlistSection(
    state: MovieUiState,
    onWatchNextQueue: () -> Unit,
    onMovieClick: (Movie) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Watchlist", "cola FIFO · ${state.watchlistMovies.size}")
        val next = state.watchlistMovies.firstOrNull()
        if (next == null) {
            EmptyNote("Vacía. Abre cualquier película y toca + Watchlist.")
            return@Column
        }
        CineCard(contentPadding = 14.dp, spacing = 14.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onMovieClick(next) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                MoviePosterCard(movie = next, width = 52.dp, compact = true, showTitle = false)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("SIGUIENTE · FRENTE", style = CineType.overline.copy(color = CineBlue))
                    Text(next.title, style = MaterialTheme.typography.titleSmall, color = CineTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${next.releaseYear} · ${next.primaryGenre}", style = MaterialTheme.typography.bodySmall, color = CineTextSecondary)
                }
                TextAction("Ver ahora", onWatchNextQueue, color = CineGreen)
            }
            if (state.watchlistMovies.size > 1) {
                HairlineDivider()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(state.watchlistMovies.drop(1), key = { idx, m -> "q_${idx}_${m.id}" }) { index, movie ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoviePosterCard(movie = movie, width = 72.dp, compact = true, showMeta = false, onClick = { onMovieClick(movie) })
                            Text("#${index + 2}", style = CineType.monoSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiarySection(
    state: MovieUiState,
    onPopLastDiary: () -> Unit,
    onMovieClick: (Movie) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(
            title = "Diary",
            trailing = "pila LIFO · ${state.diaryEntries.size}",
            action = if (state.diaryEntries.isNotEmpty()) {
                { TextAction("Deshacer", onPopLastDiary, color = CineOrange) }
            } else null
        )
        if (state.diaryEntries.isEmpty()) {
            EmptyNote("Vacío. Consulta o registra una película para apilarla.")
            return@Column
        }
        CineCard(contentPadding = 6.dp, spacing = 0.dp) {
            state.diaryEntries.take(8).forEachIndexed { idx, entry ->
                if (idx > 0) HairlineDivider(Modifier.padding(horizontal = 12.dp))
                DiaryRow(entry = entry, isTop = idx == 0, onClick = { onMovieClick(entry.movie) })
            }
        }
        if (state.diaryEntries.size > 8) {
            Text("+${state.diaryEntries.size - 8} más abajo en la pila", style = MaterialTheme.typography.bodySmall, color = CineTextMuted)
        }
    }
}

@Composable
private fun DiaryRow(entry: DiaryEntry, isTop: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                entry.movie.title,
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isTop) {
                    Text("cima", style = CineType.monoSmall.copy(color = CineGreen))
                    Text(" · ", style = CineType.monoSmall)
                }
                Text(entry.actionLabel, style = MaterialTheme.typography.bodySmall, color = CineTextMuted)
            }
        }
        Text("${String.format(Locale.US, "%.1f", entry.userStars)} ★", style = CineType.mono.copy(color = CineGreen))
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = CineTextMuted,
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .border(1.dp, CineBorder, CardShape)
            .padding(18.dp)
    )
}
