package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhan.movietreesapp.features.movies.domain.engine.BatchEngineSummary
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.presentation.components.*
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale

@Composable
fun LabTab(
    state: MovieUiState,
    onRunBatch1000: () -> Unit,
    onReloadDataset: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "El Laboratorio ⚡",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CineTextPrimary
                    )
                    Text(
                        text = "Inspector interno de memoria, Hash, Topología y Suite Batch",
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onReloadDataset,
                    enabled = !state.isLoading && !state.isBatchRunning
                ) {
                    Text("Rebuild", color = CineBlue, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 1. Hash Table Inspector
        item {
            val hash = state.hashTelemetry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineSurface)
                    .border(1.dp, CineBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CineSectionHeader(
                    title = "Inspector de Tabla Hash",
                    badge = if (hash != null) "${hash.capacity} buckets" else "N/A",
                    badgeColor = CineGreen
                )

                if (hash != null) {
                    val alphaRatio = (hash.loadFactor / hash.maxLoadFactor).toFloat().coerceIn(0f, 1f)
                    val animatedAlpha by animateFloatAsState(targetValue = alphaRatio, label = "alpha_bar")
                    val alphaColor = if (hash.loadFactor > 0.65) CineOrange else CineGreen

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Factor de carga (α = N / M)",
                                style = MaterialTheme.typography.bodySmall,
                                color = CineTextSecondary
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.4f", hash.loadFactor)} / ${hash.maxLoadFactor}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = alphaColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CineSurfaceElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedAlpha)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(alphaColor)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InspectorMetricTile(
                            label = "Colisiones",
                            value = String.format(Locale.US, "%,d", hash.totalCollisions),
                            color = CineOrange,
                            modifier = Modifier.weight(1f)
                        )
                        InspectorMetricTile(
                            label = "Bucket + largo",
                            value = "${hash.longestBucket} nodos",
                            color = CineBlue,
                            modifier = Modifier.weight(1f)
                        )
                        InspectorMetricTile(
                            label = "Rehashes",
                            value = "${hash.rehashCount}",
                            color = CineGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "${hash.occupiedBuckets} / ${hash.capacity} buckets ocupados · ${hash.size} llaves indexadas",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = CineTextMuted
                    )
                }
            }
        }

        // 2. Tree Topology Inspector
        item {
            val bstStat = state.engineStats.firstOrNull { it.engineId == EngineId.BST_ORDERED }
            val stackStat = state.engineStats.firstOrNull { it.engineId == EngineId.TREE_STACK }
            val queueStat = state.engineStats.firstOrNull { it.engineId == EngineId.TREE_QUEUE }
            val maxHeight = maxOf(
                bstStat?.height ?: 1,
                stackStat?.height ?: 1,
                queueStat?.height ?: 1,
                1
            )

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
                    title = "Inspector de Topología de Árboles",
                    badge = "log₂(N) ≈ ${String.format(Locale.US, "%.1f", state.theoreticalLog2N)}",
                    badgeColor = CineBlue
                )

                Text(
                    text = "Comparativa de altura máxima (h): BST ordenado vs. árboles degenerados en Pila (LIFO) y Cola (FIFO).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CineTextSecondary
                )

                TopologyHeightRow(
                    title = "Árbol BST Ordenado",
                    height = bstStat?.height ?: 0,
                    maxHeight = maxHeight,
                    tag = "O(log N) balance promedio",
                    color = CineGreen
                )
                TopologyHeightRow(
                    title = "Árbol Pila (LIFO)",
                    height = stackStat?.height ?: 0,
                    maxHeight = maxHeight,
                    tag = "Degenerado h = N",
                    color = CineOrange
                )
                TopologyHeightRow(
                    title = "Árbol Cola (FIFO)",
                    height = queueStat?.height ?: 0,
                    maxHeight = maxHeight,
                    tag = "Degenerado h = N",
                    color = CinePurple
                )
            }
        }

        // 3. Batch Suite (1,000 random queries)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineSurface)
                    .border(1.dp, CineBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CineSectionHeader(
                    title = "Suite Batch (1,000 consultas)",
                    badge = "Ω · Θ · O",
                    badgeColor = CineOrange
                )
                Text(
                    text = "Dispara 1,000 búsquedas aleatorias reales en paralelo sobre los 6 motores y calcula Mejor caso (Ω), Promedio (Θ) y Peor caso (O).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CineTextSecondary
                )

                Button(
                    onClick = onRunBatch1000,
                    enabled = !state.isBatchRunning && !state.isLoading && state.totalLoaded > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CineGreen,
                        contentColor = CineBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (state.isBatchRunning) "Ejecutando 1,000 consultas..." else "Correr Suite Batch (1,000 consultas)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (state.isBatchRunning) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = CineGreen,
                        trackColor = CineSurfaceElevated
                    )
                }

                if (state.batchSummaries.isNotEmpty()) {
                    BatchResultsTable(summaries = state.batchSummaries)
                }
            }
        }

        // 4. Build Times Snapshot
        if (state.buildMetrics.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CineSurface)
                        .border(1.dp, CineBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CineSectionHeader(
                        title = "Tiempos de Construcción Inicial",
                        badge = "CSV ${formatDurationMs(state.csvLoadTimeMs)}",
                        badgeColor = CineBlue
                    )
                    state.buildMetrics.sortedBy { it.timeNs }.forEach { build ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CineSurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = build.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = engineColor(build.engineId)
                            )
                            Text(
                                text = formatDurationNs(build.timeNs),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = CineTextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorMetricTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CineSurfaceElevated)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CineTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun TopologyHeightRow(
    title: String,
    height: Int,
    maxHeight: Int,
    tag: String,
    color: Color
) {
    val fraction = if (maxHeight > 0) (height.toFloat() / maxHeight).coerceIn(0.03f, 1f) else 0.03f
    val animated by animateFloatAsState(targetValue = fraction, label = "topo_bar")

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = CineTextPrimary
            )
            Text(
                text = "h = ${String.format(Locale.US, "%,d", height)}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(color.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color)
            )
        }
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = CineTextMuted
        )
    }
}

@Composable
private fun BatchResultsTable(summaries: List<BatchEngineSummary>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CineBackground)
            .border(1.dp, CineBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MOTOR",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CineTextMuted,
                modifier = Modifier.weight(1.45f)
            )
            Text(
                text = "Ω Min",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CineGreen,
                modifier = Modifier.weight(0.75f)
            )
            Text(
                text = "Θ Prom",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CineBlue,
                modifier = Modifier.weight(0.85f)
            )
            Text(
                text = "O Max",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CineOrange,
                modifier = Modifier.weight(0.85f)
            )
            Text(
                text = "Total",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CineTextSecondary,
                modifier = Modifier.weight(0.95f)
            )
        }
        HorizontalDivider(color = CineBorder)

        summaries.forEach { row ->
            val color = engineColor(row.engineId)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.45f)) {
                    Text(
                        text = engineShortTag(row.engineId),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = row.bigOLabel,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CineTextMuted,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${row.minSteps}p",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = CineTextPrimary,
                    modifier = Modifier.weight(0.75f)
                )
                Text(
                    text = String.format(Locale.US, "%.1fp", row.avgSteps),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = CineBlue,
                    modifier = Modifier.weight(0.85f)
                )
                Text(
                    text = "${row.maxSteps}p",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = CineOrange,
                    modifier = Modifier.weight(0.85f)
                )
                Text(
                    text = formatDurationMs(row.totalTimeMs),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = CineTextSecondary,
                    modifier = Modifier.weight(0.95f)
                )
            }
            HorizontalDivider(color = CineBorder.copy(alpha = 0.4f))
        }
    }
}
