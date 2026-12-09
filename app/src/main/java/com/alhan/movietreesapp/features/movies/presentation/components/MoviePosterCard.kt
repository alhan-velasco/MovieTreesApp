package com.alhan.movietreesapp.features.movies.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale
import kotlin.math.absoluteValue

private fun genreGradient(movie: Movie): List<Color> {
    val base = when (movie.primaryGenre) {
        "Horror", "Crime" -> listOf(Color(0xFF4A0E1B), Color(0xFF1A0B12), Color(0xFF0E1116))
        "Sci-Fi", "Mystery" -> listOf(Color(0xFF0D2B45), Color(0xFF161D36), Color(0xFF0C1017))
        "Action", "Adventure" -> listOf(Color(0xFF54280B), Color(0xFF281711), Color(0xFF111418))
        "Animation", "Fantasy" -> listOf(Color(0xFF3E185C), Color(0xFF1D1B3F), Color(0xFF111418))
        "Comedy", "Family" -> listOf(Color(0xFF14453D), Color(0xFF182B36), Color(0xFF10151B))
        "Romance", "Music" -> listOf(Color(0xFF5E1B3A), Color(0xFF26142A), Color(0xFF12141A))
        "Thriller" -> listOf(Color(0xFF0B3B2E), Color(0xFF13222A), Color(0xFF0D1116))
        else -> listOf(Color(0xFF233240), Color(0xFF17202A), Color(0xFF101418))
    }
    // Subtle deterministic shift per movie ID so adjacent posters feel distinct
    val variant = (movie.id.absoluteValue % 3L).toInt()
    return when (variant) {
        0 -> base
        1 -> listOf(base[0].copy(alpha = 0.95f), base[1], CineSurface)
        else -> listOf(base[1], base[0], base[2])
    }
}

private fun genreAccentColor(movie: Movie): Color = when (movie.primaryGenre) {
    "Horror", "Crime" -> CineRed
    "Sci-Fi", "Mystery" -> CineBlue
    "Action", "Adventure" -> CineOrange
    "Animation", "Fantasy" -> CinePurple
    "Thriller" -> CineGreen
    else -> CineGreen
}

/**
 * Letterboxd-style 2:3 movie poster card.
 * Uses cinematic typographic gradient posters generated offline from each movie's genre,
 * release year, and ID (or shows a URL badge if an optional external poster URL is provided).
 */
@Composable
fun MoviePosterCard(
    movie: Movie,
    modifier: Modifier = Modifier,
    width: Dp? = 112.dp,
    compact: Boolean = false,
    badgeText: String? = null,
    onClick: (() -> Unit)? = null
) {
    val gradient = genreGradient(movie)
    val accent = genreAccentColor(movie)
    val shape = RoundedCornerShape(6.dp)
    val sizedModifier = if (width != null) modifier.width(width) else modifier.fillMaxWidth()

    Box(
        modifier = sizedModifier
            .aspectRatio(2f / 3f)
            .clip(shape)
            .background(Brush.linearGradient(gradient))
            .border(1.dp, CineBorder.copy(alpha = 0.7f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        // Subtle geometric cinema backdrop rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val seed = (movie.id.absoluteValue % 100).toFloat() / 100f
            drawCircle(
                color = accent.copy(alpha = 0.14f),
                radius = size.minDimension * (0.42f + seed * 0.18f),
                center = Offset(size.width * (0.75f - seed * 0.25f), size.height * 0.28f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.09f),
                start = Offset(0f, size.height * 0.68f),
                end = Offset(size.width, size.height * 0.68f),
                strokeWidth = 1.2f
            )
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Black.copy(alpha = 0.2f),
                        1.0f to Color.Black.copy(alpha = 0.85f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 7.dp else 9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top micro-tag: Genre or custom badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = (badgeText ?: movie.primaryGenre).uppercase(),
                        fontSize = if (compact) 7.sp else 8.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1
                    )
                }
            }

            // Title + bottom year / rating strip
            Column {
                Text(
                    text = movie.title,
                    fontSize = if (compact) 11.sp else 12.sp,
                    lineHeight = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CineTextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (movie.releaseYear > 0) "${movie.releaseYear}" else "N/A",
                        fontSize = if (compact) 9.sp else 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CineTextSecondary
                    )
                    Text(
                        text = "★ ${String.format(Locale.US, "%.1f", movie.starRating)}",
                        fontSize = if (compact) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CineGreen
                    )
                }
            }
        }
    }
}
