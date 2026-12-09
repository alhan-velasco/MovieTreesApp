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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

/** Tono de fondo por género: oscuro y desaturado, para que el título sea el protagonista. */
private fun genreTint(genre: String): Color = when (genre) {
    "Horror", "Crime" -> Color(0xFF3A1820)
    "Sci-Fi", "Mystery" -> Color(0xFF14273A)
    "Action", "Adventure" -> Color(0xFF3A2614)
    "Animation", "Fantasy" -> Color(0xFF2C1F45)
    "Comedy", "Family" -> Color(0xFF16332F)
    "Romance", "Music" -> Color(0xFF3A1A2C)
    "Thriller" -> Color(0xFF14302A)
    else -> Color(0xFF1E2833)
}

private fun genreGlow(genre: String): Color = when (genre) {
    "Horror", "Crime" -> CineRed
    "Sci-Fi", "Mystery" -> CineBlue
    "Action", "Adventure" -> CineOrange
    "Animation", "Fantasy" -> CinePurple
    else -> CineGreen
}

/**
 * Póster 2:3 tipográfico (no hay imágenes reales): degradado suave por género, un halo
 * tenue y un velo inferior para leer título, año y rating.
 */
@Composable
fun MoviePosterCard(
    movie: Movie,
    modifier: Modifier = Modifier,
    width: Dp? = 120.dp,
    compact: Boolean = false,
    badgeText: String? = null,
    showTitle: Boolean = true,
    showMeta: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(if (compact) 10.dp else 12.dp)
    val tint = genreTint(movie.primaryGenre)
    val glow = genreGlow(movie.primaryGenre)
    val seed = (movie.id.absoluteValue % 100).toFloat() / 100f
    val sizedModifier = if (width != null) modifier.width(width) else modifier.fillMaxWidth()
    val rating = String.format(Locale.US, "%.1f", movie.starRating)

    Box(
        modifier = sizedModifier
            .aspectRatio(2f / 3f)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(tint, CineSurface)))
            .border(1.dp, Color.White.copy(alpha = 0.06f), shape)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
            .semantics { contentDescription = "${movie.title}, ${movie.releaseYear}, $rating estrellas" }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(glow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * (0.3f + seed * 0.5f), size.height * 0.25f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * (0.3f + seed * 0.5f), size.height * 0.25f)
            )
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.75f)
                    )
                )
        )

        if (badgeText != null) {
            Text(
                text = badgeText.uppercase(Locale.getDefault()),
                fontSize = 8.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold,
                color = CineTextPrimary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }

        if (showTitle) Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(if (compact) 9.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.titleSmall,
                fontSize = if (compact) 12.sp else 13.sp,
                lineHeight = if (compact) 15.sp else 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = CineTextPrimary,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis
            )
            if (showMeta) Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (movie.releaseYear > 0) "${movie.releaseYear}" else "—",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = CineTextSecondary
                )
                Text(
                    text = "★ $rating",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = CineGreen
                )
            }
        }
    }
}
