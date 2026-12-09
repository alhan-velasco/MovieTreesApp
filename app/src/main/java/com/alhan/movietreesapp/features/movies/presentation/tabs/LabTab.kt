package com.alhan.movietreesapp.features.movies.presentation.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alhan.movietreesapp.features.movies.domain.engine.BatchEngineSummary
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.presentation.components.*
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale
import kotlin.math.ceil

private const val TREE_VIEW_DEPTH = 4

@Composable
fun LabTab(
    state: MovieUiState,
    onRunBatch1000: () -> Unit,
    onRunScaling: () -> Unit,
    onReloadDataset: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PageHeader(
                title = "Laboratorio",
                subtitle = "${fmtInt(state.totalLoaded)} títulos únicos · ${fmtInt(state.duplicatesRemoved)} duplicados descartados",
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                GhostButton(
                    text = "Rebuild",
                    onClick = onReloadDataset,
                    enabled = !state.isLoading && !state.isBatchRunning
                )
            }
        }

        // --- Tabla hash ---
        item { SectionLabel("Tabla hash propia") }
        item { HashKpis(state) }

        // --- Árboles ---
        item { SectionLabel("Árboles") }
        item { TreeKpis(state) }
        item { HeightComparisonCard(state) }
        item { TreeShapeCard(state) }

        // --- Rendimiento ---
        item { SectionLabel("Rendimiento") }
        item { BatchCard(state, onRunBatch1000) }
        item { ScalingCard(state, onRunScaling) }
        if (state.buildMetrics.isNotEmpty()) {
            item { BuildTimesCard(state) }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = CineType.overline,
        modifier = Modifier.padding(top = 16.dp, bottom = 2.dp)
    )
}

/** Dos tarjetas por fila con la misma altura. */
@Composable
private fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

private fun RowScope.tile(): Modifier = Modifier.weight(1f).fillMaxHeight()

// --- 1. Tabla hash ---

@Composable
private fun HashKpis(state: MovieUiState) {
    val hash = state.hashTelemetry
    if (hash == null) {
        CineCard { Text("Sin datos todavía.", style = MaterialTheme.typography.bodySmall, color = CineTextMuted) }
        return
    }
    val warn = hash.loadFactor > 0.65
    val ringColor = if (warn) CineOrange else CineGreen

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TileRow {
            Column(
                modifier = tile()
                    .clip(CardShape)
                    .background(CineSurface)
                    .border(1.dp, CineBorder, CardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Factor de carga α", style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(
                        fraction = (hash.loadFactor / hash.maxLoadFactor).toFloat(),
                        color = ringColor,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(String.format(Locale.US, "%.3f", hash.loadFactor), style = CineType.kpiSmall)
                        Text("máx ${hash.maxLoadFactor}", style = CineType.monoSmall, maxLines = 1)
                    }
                }
            }
            KpiTile(
                label = "Colisiones",
                value = fmtInt(hash.totalCollisions),
                caption = "${fmtInt(hash.size)} llaves",
                accent = CineOrange,
                modifier = tile()
            )
        }
        TileRow {
            KpiTile(
                label = "Rehashes",
                value = "${hash.rehashCount}",
                caption = "${fmtInt(hash.capacity)} buckets",
                accent = CineBlue,
                modifier = tile()
            )
            KpiTile(
                label = "Bucket más largo",
                value = "${hash.longestBucket}",
                unit = "nodos",
                caption = "${fmtInt(hash.occupiedBuckets)} / ${fmtInt(hash.capacity)} ocupados",
                modifier = tile()
            )
        }
    }
}

// --- 2. Árboles ---

private fun MovieUiState.heightOf(id: EngineId): Int =
    engineStats.firstOrNull { it.engineId == id }?.height ?: 0

@Composable
private fun TreeKpis(state: MovieUiState) {
    val log2n = state.theoreticalLog2N
    val bst = state.heightOf(EngineId.BST_ORDERED)
    val avl = state.heightOf(EngineId.AVL_BALANCED)
    val degenerate = maxOf(state.heightOf(EngineId.TREE_STACK), state.heightOf(EngineId.TREE_QUEUE))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TileRow {
            KpiTile(
                label = "Altura BST",
                value = fmtInt(bst),
                caption = "sin balancear",
                accent = engineColor(EngineId.BST_ORDERED),
                modifier = tile()
            )
            KpiTile(
                label = "Degenerado",
                value = fmtInt(degenerate),
                caption = "pila / cola · h = N",
                accent = engineColor(EngineId.TREE_STACK),
                modifier = tile()
            )
        }
        TileRow {
            KpiTile(
                label = "Altura AVL",
                value = fmtInt(avl),
                caption = "≤ 1.44·log₂N ≈ ${String.format(Locale.US, "%.0f", 1.44 * log2n)}",
                accent = engineColor(EngineId.AVL_BALANCED),
                modifier = tile()
            )
            KpiTile(
                label = "Ideal",
                value = "${ceil(log2n + 1e-9).toInt()}",
                caption = "log₂N ≈ ${String.format(Locale.US, "%.1f", log2n)}",
                modifier = tile()
            )
        }
    }
}

@Composable
private fun HeightComparisonCard(state: MovieUiState) {
    val rows = listOf(
        EngineId.AVL_BALANCED to "AVL",
        EngineId.BST_ORDERED to "BST",
        EngineId.TREE_STACK to "Pila",
        EngineId.TREE_QUEUE to "Cola"
    ).map { (id, name) -> Triple(id, name, state.heightOf(id)) }
    val max = rows.maxOf { it.third }.coerceAtLeast(1)

    CineCard {
        Text("Altura = pasos de la peor búsqueda", style = MaterialTheme.typography.titleSmall, color = CineTextPrimary)
        rows.forEach { (id, name, h) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EngineDot(id, 7.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(name, style = MaterialTheme.typography.bodySmall, color = CineTextPrimary, modifier = Modifier.weight(1f))
                    Text("h = ${fmtInt(h)}", style = CineType.mono)
                }
                ThinBar(fraction = h.toFloat() / max, color = engineColor(id))
            }
        }
    }
}

@Composable
private fun TreeShapeCard(state: MovieUiState) {
    var showAvl by rememberSaveable { mutableStateOf(false) }
    val engineId = if (showAvl) EngineId.AVL_BALANCED else EngineId.BST_ORDERED
    val nodes = state.treeSnapshots[engineId].orEmpty()
    val possible = (1 shl TREE_VIEW_DEPTH) - 1

    CineCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Forma del árbol", style = MaterialTheme.typography.titleSmall, color = CineTextPrimary)
                Text("primeros $TREE_VIEW_DEPTH niveles · ${nodes.size}/$possible nodos", style = CineType.monoSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CineFilterChip("BST", !showAvl, engineColor(EngineId.BST_ORDERED), { showAvl = false })
                CineFilterChip("AVL", showAvl, engineColor(EngineId.AVL_BALANCED), { showAvl = true })
            }
        }
        if (nodes.isEmpty()) {
            Text("El árbol está vacío.", style = MaterialTheme.typography.bodySmall, color = CineTextMuted)
        } else {
            TreeDiagram(nodes = nodes, maxDepth = TREE_VIEW_DEPTH, color = engineColor(engineId))
            Text(
                text = "Raíz · ${nodes.first { it.depth == 0 }.title}",
                style = MaterialTheme.typography.bodySmall,
                color = CineTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// --- 3. Rendimiento ---

@Composable
private fun BatchCard(state: MovieUiState, onRunBatch1000: () -> Unit) {
    CineCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Suite batch", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            Text(
                "1,000 títulos al azar por motor, en secuencia y con calentamiento JIT. Pasos Ω · Θ · O y mediana de tiempo.",
                style = MaterialTheme.typography.bodySmall,
                color = CineTextSecondary
            )
        }
        PrimaryButton(
            text = if (state.isBatchRunning) "Ejecutando…" else "Correr 1,000 consultas",
            onClick = onRunBatch1000,
            enabled = !state.isBatchRunning && !state.isLoading && state.totalLoaded > 0,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.isBatchRunning) ThinProgress(CineGreen)
        if (state.batchSummaries.isNotEmpty()) BatchResultsTable(state.batchSummaries)
    }
}

@Composable
private fun ScalingCard(state: MovieUiState, onRunScaling: () -> Unit) {
    var logScale by rememberSaveable { mutableStateOf(true) }
    var showTable by rememberSaveable { mutableStateOf(false) }
    val result = state.scalingResult

    CineCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Crecimiento con N", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            Text(
                "Pasos promedio de búsqueda con 250 → N películas. Muestra la forma O(1), O(log N) y O(N).",
                style = MaterialTheme.typography.bodySmall,
                color = CineTextSecondary
            )
        }
        PrimaryButton(
            text = when {
                state.isScalingRunning -> "Midiendo…"
                result == null -> "Medir crecimiento"
                else -> "Volver a medir"
            },
            onClick = onRunScaling,
            enabled = !state.isScalingRunning && !state.isLoading && state.totalLoaded > 0,
            color = CinePurple,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.isScalingRunning) ThinProgress(CinePurple)

        if (result != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CineFilterChip("Log", logScale && !showTable, onClick = { logScale = true; showTable = false })
                CineFilterChip("Lineal", !logScale && !showTable, onClick = { logScale = false; showTable = false })
                CineFilterChip("Tabla", showTable, onClick = { showTable = true })
            }
            if (showTable) {
                ScalingTable(result = result)
            } else {
                ScalingChart(result = result, logScale = logScale)
                ScalingLegend(result = result)
                Text(
                    "Toca o desliza la gráfica para ver cada N. HashMap nativo no aparece: sus pasos no son observables.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CineTextMuted
                )
            }
        }
    }
}

@Composable
private fun BuildTimesCard(state: MovieUiState) {
    CineCard(spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Construcción inicial", style = MaterialTheme.typography.titleSmall, color = CineTextPrimary, modifier = Modifier.weight(1f))
            Text("CSV ${formatDurationMs(state.csvLoadTimeMs)}", style = CineType.monoSmall)
        }
        state.buildMetrics.sortedBy { it.timeNs }.forEach { build ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                EngineDot(build.engineId, 7.dp)
                Spacer(Modifier.width(10.dp))
                Text(build.displayName, style = MaterialTheme.typography.bodySmall, color = CineTextPrimary, modifier = Modifier.weight(1f))
                Text(formatDurationNs(build.timeNs), style = CineType.mono)
            }
        }
        Text("En paralelo: tiempos orientativos.", style = MaterialTheme.typography.bodySmall, color = CineTextMuted)
    }
}

@Composable
private fun ThinProgress(color: Color) {
    LinearProgressIndicator(
        modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(50)),
        color = color,
        trackColor = CineSurfaceElevated
    )
}

@Composable
private fun BatchResultsTable(summaries: List<BatchEngineSummary>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            HeaderCell("Motor", 1.5f)
            HeaderCell("Ω", 0.6f)
            HeaderCell("Θ", 0.8f)
            HeaderCell("O", 0.7f)
            HeaderCell("Mediana", 1.0f)
        }
        HairlineDivider()
        summaries.forEach { row ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1.5f), verticalAlignment = Alignment.CenterVertically) {
                    EngineDot(row.engineId, 7.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        engineShortTag(row.engineId),
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (row.stepsMeasured) {
                    ValueCell("${row.minSteps}", 0.6f)
                    ValueCell(String.format(Locale.US, "%.1f", row.avgSteps), 0.8f, CineTextPrimary)
                    ValueCell("${row.maxSteps}", 0.7f)
                } else {
                    ValueCell("n/d", 0.6f)
                    ValueCell("n/d", 0.8f)
                    ValueCell("n/d", 0.7f)
                }
                Column(Modifier.weight(1.0f)) {
                    Text(formatDurationNs(row.medianTimeNs), style = CineType.mono)
                    Text("p95 ${formatDurationNs(row.p95TimeNs)}", style = CineType.monoSmall.copy(color = CineTextMuted))
                }
            }
        }
        Text("Pasos por consulta. n/d: HashMap nativo es caja negra.", style = MaterialTheme.typography.bodySmall, color = CineTextMuted)
    }
}

@Composable
private fun RowScope.HeaderCell(text: String, weight: Float) {
    Text(text, style = CineType.monoSmall.copy(color = CineTextMuted), modifier = Modifier.weight(weight))
}

@Composable
private fun RowScope.ValueCell(text: String, weight: Float, color: Color = CineTextSecondary) {
    Text(text, style = CineType.mono.copy(color = color), modifier = Modifier.weight(weight))
}

private fun fmtInt(n: Int): String = String.format(Locale.US, "%,d", n)
