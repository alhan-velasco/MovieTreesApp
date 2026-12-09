package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.presentation.components.*
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFilmModal(
    state: MovieUiState,
    onDismiss: () -> Unit,
    onInsertFilm: (title: String, year: Int, genre: String, rating5: Double, overview: String) -> Unit,
    onRunStressTest: (count: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("2026") }
    var selectedGenre by remember { mutableStateOf("Sci-Fi") }
    var starRating by remember { mutableFloatStateOf(4.5f) }
    var overview by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Add a Film",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CineTextPrimary
                    )
                    Text(
                        text = "Inserta en RAM en los ${state.engineCount} motores simultáneamente",
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(CineIcons.Close, contentDescription = "Cerrar", tint = CineTextSecondary)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título de la película") },
                placeholder = { Text("Ej. Blade Runner 2099") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CineBackground,
                    unfocusedContainerColor = CineBackground,
                    focusedBorderColor = CineGreen,
                    unfocusedBorderColor = CineBorder,
                    focusedTextColor = CineTextPrimary,
                    unfocusedTextColor = CineTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { if (it.length <= 4) yearText = it.filter(Char::isDigit) },
                    label = { Text("Año") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CineBackground,
                        unfocusedContainerColor = CineBackground,
                        focusedBorderColor = CineGreen,
                        unfocusedBorderColor = CineBorder,
                        focusedTextColor = CineTextPrimary,
                        unfocusedTextColor = CineTextPrimary
                    ),
                    modifier = Modifier.width(110.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    val snapped = (starRating * 2f).roundToInt() / 2.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Rating", style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                        Text(
                            text = "${String.format(Locale.US, "%.1f", snapped)} ★",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CineGreen
                        )
                    }
                    Slider(
                        value = starRating,
                        onValueChange = { starRating = it },
                        valueRange = 0.5f..5.0f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = CineGreen,
                            activeTrackColor = CineGreen,
                            inactiveTrackColor = CineBorder
                        )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Género", style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Movie.ALL_GENRE_NAMES.forEach { genre ->
                        CineFilterChip(
                            label = genre,
                            selected = selectedGenre == genre,
                            accentColor = CineGreen,
                            onClick = { selectedGenre = genre }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = overview,
                onValueChange = { overview = it },
                label = { Text("Sinopsis breve (opcional)") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CineBackground,
                    unfocusedContainerColor = CineBackground,
                    focusedBorderColor = CineGreen,
                    unfocusedBorderColor = CineBorder,
                    focusedTextColor = CineTextPrimary,
                    unfocusedTextColor = CineTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val parsedYear = yearText.toIntOrNull() ?: 2026
                    val snapped = (starRating * 2f).roundToInt() / 2.0
                    onInsertFilm(title, parsedYear, selectedGenre, snapped, overview)
                },
                enabled = title.isNotBlank() && !state.isLoading && !state.isStressRunning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CineGreen,
                    contentColor = CineBackground
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar en 6 estructuras (RAM)", fontWeight = FontWeight.ExtraBold)
            }

            // Live Insert Telemetry
            if (state.insertMetrics.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CineBackground)
                        .border(1.dp, CineBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val rehashed = state.insertMetrics.any { it.rehashed }
                    CineSectionHeader(
                        title = "Costo de inserción en RAM",
                        badge = if (rehashed) "REHASH ACTIVADO" else "${state.totalLoaded} registros",
                        badgeColor = if (rehashed) CineOrange else CineGreen
                    )
                    TelemetryInsertBars(metrics = state.insertMetrics)
                }
            }

            // Stress Test Section (Rehashing + BST pointer growth)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CineSurfaceElevated)
                    .border(1.dp, CineOrange.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CineSectionHeader(
                    title = "Pruebas de Estrés en Vivo",
                    badge = "Hash & BST",
                    badgeColor = CineOrange
                )
                Text(
                    text = "Inyecta lotes sintéticos en paralelo para forzar el factor de carga α > 0.75 (Rehashing) y observar el crecimiento del BST.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CineTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onRunStressTest(100) },
                        enabled = !state.isStressRunning && !state.isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+100 Films", color = CineOrange, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onRunStressTest(500) },
                        enabled = !state.isStressRunning && !state.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CineOrange,
                            contentColor = CineBackground
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+500 Estrés", fontWeight = FontWeight.Bold)
                    }
                }

                if (state.isStressRunning) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = CineOrange,
                        trackColor = CineSurface
                    )
                }

                state.stressTestSummary?.let { summary ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CineBackground)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "+${summary.insertedCount} registros en ${formatDurationMs(summary.totalTimeMs)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CineOrange
                        )
                        Text(
                            text = "Rehashes Hash: ${summary.rehashesTriggered} · α: ${String.format(Locale.US, "%.3f", summary.loadFactorBefore)} → ${String.format(Locale.US, "%.3f", summary.loadFactorAfter)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = CineTextSecondary
                        )
                        Text(
                            text = "Altura BST (sin balancear): ${summary.bstHeightBefore} → ${summary.bstHeightAfter}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = CineTextSecondary
                        )
                        Text(
                            text = "Altura AVL (balanceado): ${summary.avlHeightBefore} → ${summary.avlHeightAfter}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = CineTextSecondary
                        )
                        Text(
                            text = "Los títulos de estrés llegan en orden: el BST crece como una lista, el AVL rota y se mantiene en ~log₂(N).",
                            style = MaterialTheme.typography.labelSmall,
                            color = CineTextMuted
                        )
                    }
                }
            }
        }
    }
}
