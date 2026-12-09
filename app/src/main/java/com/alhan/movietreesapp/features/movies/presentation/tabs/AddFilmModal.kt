package com.alhan.movietreesapp.features.movies.presentation.tabs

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
    val snapped = (starRating * 2f).roundToInt() / 2.0
    val busy = state.isLoading || state.isStressRunning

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Nueva película", style = MaterialTheme.typography.headlineSmall, color = CineTextPrimary)
                    Text(
                        "Se inserta en RAM en los ${state.engineCount} motores a la vez",
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(CineIcons.Close, contentDescription = "Cerrar", tint = CineTextSecondary)
                }
            }

            CineCard(spacing = 18.dp) {
                CineTextField(value = title, onValueChange = { title = it }, label = "Título", placeholder = "Ej. Blade Runner 2099")

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CineTextField(
                        value = yearText,
                        onValueChange = { if (it.length <= 4) yearText = it.filter(Char::isDigit) },
                        label = "Año",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.width(104.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Rating", style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                            Text("${String.format(Locale.US, "%.1f", snapped)} ★", style = CineType.mono.copy(color = CineGreen))
                        }
                        Slider(
                            value = starRating,
                            onValueChange = { starRating = it },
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
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Género", style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Movie.ALL_GENRE_NAMES.forEach { genre ->
                            CineFilterChip(label = genre, selected = selectedGenre == genre, onClick = { selectedGenre = genre })
                        }
                    }
                }

                CineTextField(
                    value = overview,
                    onValueChange = { overview = it },
                    label = "Sinopsis (opcional)",
                    singleLine = false
                )
            }

            PrimaryButton(
                text = "Insertar en ${state.engineCount} motores",
                onClick = { onInsertFilm(title, yearText.toIntOrNull() ?: 2026, selectedGenre, snapped, overview) },
                enabled = title.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth()
            )

            if (state.insertMetrics.isNotEmpty()) {
                CineCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Costo de inserción", style = MaterialTheme.typography.titleSmall, color = CineTextPrimary, modifier = Modifier.weight(1f))
                        state.lastInsertedMovie?.let {
                            Text(it.title, style = CineType.monoSmall, maxLines = 1, modifier = Modifier.widthIn(max = 160.dp))
                        }
                    }
                    TelemetryInsertBars(metrics = state.insertMetrics)
                }
            }

            StressSection(state = state, busy = busy, onRunStressTest = onRunStressTest)
        }
    }
}

@Composable
private fun StressSection(state: MovieUiState, busy: Boolean, onRunStressTest: (Int) -> Unit) {
    CineCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Prueba de estrés", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            Text(
                "Inserta títulos sintéticos en orden para forzar rehashes (α > 0.75) y ver cómo crece el BST frente al AVL.",
                style = MaterialTheme.typography.bodySmall,
                color = CineTextSecondary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("+100", onClick = { onRunStressTest(100) }, enabled = !busy, color = CineOrange, modifier = Modifier.weight(1f))
            GhostButton("+500", onClick = { onRunStressTest(500) }, enabled = !busy, color = CineOrange, modifier = Modifier.weight(1f))
        }
        if (state.isStressRunning) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(50)),
                color = CineOrange,
                trackColor = CineSurfaceElevated
            )
        }

        state.stressTestSummary?.let { s ->
            HairlineDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("+${s.insertedCount} registros", style = MaterialTheme.typography.bodySmall, color = CineTextPrimary, modifier = Modifier.weight(1f))
                MetricPill(formatDurationMs(s.totalTimeMs), accent = CineOrange)
            }
            Row(Modifier.fillMaxWidth()) {
                StressStat("Rehashes", "${s.rehashesTriggered}", Modifier.weight(1f))
                StressStat("α", "${f3(s.loadFactorBefore)}→${f3(s.loadFactorAfter)}", Modifier.weight(1.4f))
            }
            Row(Modifier.fillMaxWidth()) {
                StressStat("Altura BST", "${s.bstHeightBefore}→${s.bstHeightAfter}", Modifier.weight(1f))
                StressStat("Altura AVL", "${s.avlHeightBefore}→${s.avlHeightAfter}", Modifier.weight(1.4f))
            }
            Text(
                "Los títulos llegan ordenados: el BST crece como lista; el AVL rota y se queda en ~log₂N.",
                style = MaterialTheme.typography.bodySmall,
                color = CineTextMuted
            )
        }
    }
}

@Composable
private fun StressStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
        Text(value, style = CineType.kpiSmall, maxLines = 1)
    }
}

@Composable
private fun CineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    placeholder: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = CineTextMuted) } },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = ControlShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CineBackground,
            unfocusedContainerColor = CineBackground,
            focusedBorderColor = CineGreen.copy(alpha = 0.7f),
            unfocusedBorderColor = CineBorder,
            focusedLabelColor = CineGreen,
            unfocusedLabelColor = CineTextSecondary,
            focusedTextColor = CineTextPrimary,
            unfocusedTextColor = CineTextPrimary,
            cursorColor = CineGreen
        ),
        modifier = modifier
    )
}

private fun f3(v: Double): String = String.format(Locale.US, "%.3f", v)
