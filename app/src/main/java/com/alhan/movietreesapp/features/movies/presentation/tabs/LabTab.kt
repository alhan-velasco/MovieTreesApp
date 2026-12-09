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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
                        text = "${state.totalLoaded} títulos únicos · ${state.duplicatesRemoved} duplicados del CSV descartados",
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

        item { HashInspectorCard(state) }
        item { TopologyCard(state) }
        item { TreeShapeCard(state) }
        item { BatchCard(state, onRunBatch1000) }
        item { ScalingCard(state, onRunScaling) }

        if (state.buildMetrics.isNotEmpty()) {
            item { BuildTimesCard(state) }
        }
    }
}

@Composable
private fun LabCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CineSurface)
            .border(1.dp, CineBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun CardBody(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = CineTextSecondary)
}

// --- 1. Tabla hash ---

@Composable
private fun HashInspectorCard(state: MovieUiState) {
    val hash = state.hashTelemetry
    LabCard {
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
                        color = CineTextPrimary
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
                InspectorMetricTile("Colisiones", String.format(Locale.US, "%,d", hash.totalCollisions), CineOrange, Modifier.weight(1f))
                InspectorMetricTile("Bucket + largo", "${hash.longestBucket} nodos", CineBlue, Modifier.weight(1f))
                InspectorMetricTile("Rehashes", "${hash.rehashCount}", CineGreen, Modifier.weight(1f))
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

// --- 2. Alturas ---

@Composable
private fun TopologyCard(state: MovieUiState) {
    fun heightOf(id: EngineId) = state.engineStats.firstOrNull { it.engineId == id }?.height ?: 0
    val bst = heightOf(EngineId.BST_ORDERED)
    val avl = heightOf(EngineId.AVL_BALANCED)
    val stack = heightOf(EngineId.TREE_STACK)
    val queue = heightOf(EngineId.TREE_QUEUE)
    val maxHeight = maxOf(bst, avl, stack, queue, 1)
    val log2n = state.theoreticalLog2N

    LabCard {
        CineSectionHeader(
            title = "Inspector de Topología de Árboles",
            badge = "log₂(N) ≈ ${String.format(Locale.US, "%.1f", log2n)}",
            badgeColor = CineBlue
        )
        CardBody(
            "Altura (h) = pasos de la peor búsqueda. Mismos datos, cuatro formas de insertar. " +
                "Un árbol perfecto tendría h ≈ ${kotlin.math.ceil(log2n + 1e-9).toInt()}."
        )

        TopologyHeightRow(
            title = "Árbol AVL Balanceado",
            height = avl,
            maxHeight = maxHeight,
            tag = "Garantía: h ≤ 1.44·log₂(N) ≈ ${String.format(Locale.US, "%.0f", 1.44 * log2n)}",
            color = engineColor(EngineId.AVL_BALANCED)
        )
        TopologyHeightRow(
            title = "Árbol BST Ordenado",
            height = bst,
            maxHeight = maxHeight,
            tag = "Sin balanceo: depende del orden de llegada (prom. ≈ 2.99·log₂N, peor N)",
            color = engineColor(EngineId.BST_ORDERED)
        )
        TopologyHeightRow(
            title = "Árbol Pila (LIFO)",
            height = stack,
            maxHeight = maxHeight,
            tag = "Degenerado h = N",
            color = engineColor(EngineId.TREE_STACK)
        )
        TopologyHeightRow(
            title = "Árbol Cola (FIFO)",
            height = queue,
            maxHeight = maxHeight,
            tag = "Degenerado h = N",
            color = engineColor(EngineId.TREE_QUEUE)
        )
    }
}

// --- 3. Forma real de los árboles ---

@Composable
private fun TreeShapeCard(state: MovieUiState) {
    var showAvl by rememberSaveable { mutableStateOf(false) }
    val engineId = if (showAvl) EngineId.AVL_BALANCED else EngineId.BST_ORDERED
    val nodes = state.treeSnapshots[engineId].orEmpty()
    val totalHeight = state.engineStats.firstOrNull { it.engineId == engineId }?.height ?: 0
    val possible = (1 shl TREE_VIEW_DEPTH) - 1

    LabCard {
        CineSectionHeader(
            title = "Forma de los primeros $TREE_VIEW_DEPTH niveles",
            badge = "${nodes.size} / $possible nodos",
            badgeColor = engineColor(engineId)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CineFilterChip(
                label = "BST",
                selected = !showAvl,
                accentColor = engineColor(EngineId.BST_ORDERED),
                onClick = { showAvl = false }
            )
            CineFilterChip(
                label = "AVL",
                selected = showAvl,
                accentColor = engineColor(EngineId.AVL_BALANCED),
                onClick = { showAvl = true }
            )
        }

        if (nodes.isEmpty()) {
            CardBody("El árbol está vacío.")
        } else {
            TreeDiagram(nodes = nodes, maxDepth = TREE_VIEW_DEPTH, color = engineColor(engineId))
            val root = nodes.first { it.depth == 0 }
            val children = nodes.filter { it.depth == 1 }.sortedBy { it.position }.joinToString(" · ") { it.title }
            Text(
                text = "Raíz: ${root.title}" + if (children.isNotEmpty()) "\nHijos: $children" else "",
                style = MaterialTheme.typography.labelSmall,
                color = CineTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            CardBody(
                "Altura total: $totalHeight. Cada hueco en los primeros niveles es una rama que " +
                    "el árbol empuja más abajo. El AVL llena sus niveles; el BST depende del orden del CSV " +
                    "(y tras la prueba de estrés, de títulos que llegan ya ordenados)."
            )
        }
    }
}

// --- 4. Suite batch ---

@Composable
private fun BatchCard(state: MovieUiState, onRunBatch1000: () -> Unit) {
    LabCard {
        CineSectionHeader(title = "Suite Batch (1,000 consultas)", badge = "Ω · Θ · O", badgeColor = CineOrange)
        CardBody(
            "1,000 títulos al azar sobre cada motor, uno tras otro (sin competir por CPU), " +
                "con 200 búsquedas de calentamiento previas para el JIT. Pasos: mejor (Ω), " +
                "promedio (Θ) y peor caso (O). Tiempo: mediana por consulta, robusta al ruido."
        )

        Button(
            onClick = onRunBatch1000,
            enabled = !state.isBatchRunning && !state.isLoading && state.totalLoaded > 0,
            colors = ButtonDefaults.buttonColors(containerColor = CineGreen, contentColor = CineBackground),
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

// --- 5. Crecimiento con N ---

@Composable
private fun ScalingCard(state: MovieUiState, onRunScaling: () -> Unit) {
    var logScale by rememberSaveable { mutableStateOf(true) }
    var showTable by rememberSaveable { mutableStateOf(false) }
    val result = state.scalingResult

    LabCard {
        CineSectionHeader(title = "Crecimiento: pasos vs N", badge = "O(1) · O(log N) · O(N)", badgeColor = CinePurple)
        CardBody(
            "Construye motores nuevos con 250, 500, 1k, 2.5k, 5k y todas las películas (subconjuntos " +
                "aleatorios) y promedia los pasos de 200 búsquedas en cada tamaño. Se miden pasos, no " +
                "tiempo, para ver la forma de la curva sin ruido del dispositivo."
        )

        Button(
            onClick = onRunScaling,
            enabled = !state.isScalingRunning && !state.isLoading && state.totalLoaded > 0,
            colors = ButtonDefaults.buttonColors(containerColor = CinePurple, contentColor = CineBackground),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (state.isScalingRunning) "Midiendo curvas..." else if (result == null) "Medir crecimiento" else "Volver a medir",
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (state.isScalingRunning) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = CinePurple,
                trackColor = CineSurfaceElevated
            )
        }

        if (result != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CineFilterChip(label = "Escala log", selected = logScale, onClick = { logScale = true })
                CineFilterChip(label = "Escala lineal", selected = !logScale, onClick = { logScale = false })
                CineFilterChip(label = "Tabla", selected = showTable, onClick = { showTable = !showTable })
            }
            if (showTable) {
                ScalingTable(result = result)
            } else {
                ScalingChart(result = result, logScale = logScale)
                ScalingLegend(result = result)
                Text(
                    text = "Toca o desliza sobre la gráfica para ver los valores en cada N. " +
                        if (logScale) "En escala log, O(log N) sube despacio y O(1) queda plana."
                        else "En escala lineal, las rectas son O(N); las demás quedan pegadas al piso.",
                    style = MaterialTheme.typography.labelSmall,
                    color = CineTextMuted
                )
            }
            Text(
                text = "HashMap nativo no aparece: sus pasos internos no son observables.",
                style = MaterialTheme.typography.labelSmall,
                color = CineTextMuted
            )
        }
    }
}

// --- 6. Construcción ---

@Composable
private fun BuildTimesCard(state: MovieUiState) {
    LabCard {
        CineSectionHeader(
            title = "Tiempos de Construcción Inicial",
            badge = "CSV ${formatDurationMs(state.csvLoadTimeMs)}",
            badgeColor = CineBlue
        )
        CardBody("Construcción en paralelo: los tiempos son orientativos porque los motores comparten CPU.")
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EngineDot(build.engineId)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = build.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CineTextPrimary
                    )
                }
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

@Composable
private fun EngineDot(engineId: EngineId) {
    Box(
        Modifier
            .size(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(engineColor(engineId))
    )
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
                color = CineTextPrimary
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderCell("MOTOR", 1.45f)
            HeaderCell("Ω Min", 0.7f)
            HeaderCell("Θ Prom", 0.85f)
            HeaderCell("O Max", 0.8f)
            HeaderCell("Mediana", 1.0f)
        }
        HorizontalDivider(color = CineBorder)

        summaries.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EngineDot(row.engineId)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = engineShortTag(row.engineId),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CineTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = row.bigOLabel,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CineTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (row.stepsMeasured) {
                    ValueCell("${row.minSteps}p", 0.7f)
                    ValueCell(String.format(Locale.US, "%.1fp", row.avgSteps), 0.85f, bold = true)
                    ValueCell("${row.maxSteps}p", 0.8f)
                } else {
                    ValueCell("n/d", 0.7f)
                    ValueCell("n/d", 0.85f)
                    ValueCell("n/d", 0.8f)
                }
                Column(modifier = Modifier.weight(1.0f)) {
                    Text(
                        text = formatDurationNs(row.medianTimeNs),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = CineTextPrimary
                    )
                    Text(
                        text = "p95 ${formatDurationNs(row.p95TimeNs)}",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CineTextMuted
                    )
                }
            }
            HorizontalDivider(color = CineBorder.copy(alpha = 0.4f))
        }
        Text(
            text = "n/d: HashMap nativo es caja negra; compáralo por tiempo.",
            fontSize = 9.sp,
            color = CineTextMuted
        )
    }
}

@Composable
private fun RowScope.HeaderCell(text: String, weight: Float) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = CineTextMuted,
        modifier = Modifier.weight(weight)
    )
}

@Composable
private fun RowScope.ValueCell(text: String, weight: Float, bold: Boolean = false) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = CineTextPrimary,
        modifier = Modifier.weight(weight)
    )
}
