package com.alhan.movietreesapp.features.movies.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhan.movietreesapp.features.movies.domain.engine.ScalingResult
import com.alhan.movietreesapp.features.movies.domain.tree.TreeSnapshotNode
import com.alhan.movietreesapp.ui.theme.CineBorder
import com.alhan.movietreesapp.ui.theme.CineSurface
import com.alhan.movietreesapp.ui.theme.CineSurfaceElevated
import com.alhan.movietreesapp.ui.theme.CineTextMuted
import com.alhan.movietreesapp.ui.theme.CineTextPrimary
import com.alhan.movietreesapp.ui.theme.CineTextSecondary
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------------------
// Curva de crecimiento: pasos promedio de búsqueda vs N
// ---------------------------------------------------------------------------------------

/**
 * Gráfica de líneas (un eje Y, sin doble escala). En escala lineal se ve la diferencia
 * O(N) vs. el resto; en escala logarítmica se separan O(1) y O(log N), que en lineal
 * quedan pegadas al piso. Tocar o deslizar muestra una cruz con los valores de cada motor.
 */
@Composable
fun ScalingChart(
    result: ScalingResult,
    logScale: Boolean,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var selectedIndex by remember(result) { mutableStateOf<Int?>(null) }

    val sizes = result.sizes
    if (sizes.isEmpty() || result.series.isEmpty()) return
    val maxN = sizes.last().toFloat()
    val rawMaxY = result.series.maxOf { s -> s.points.maxOf { it.avgSteps } }.coerceAtLeast(1.0)
    val yTop = if (logScale) 10.0.pow(ceil(log10(rawMaxY)).coerceAtLeast(1.0)) else niceCeil(rawMaxY)

    val axisStyle = TextStyle(color = CineTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
    val tipTitleStyle = TextStyle(color = CineTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    val tipStyle = TextStyle(color = CineTextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)

    fun geometry(width: Float, height: Float, density: Float) = ChartGeometry(
        left = 40f * density,
        right = width - 10f * density,
        top = 10f * density,
        bottom = height - 22f * density
    )

    fun yFraction(v: Double): Float = if (logScale) {
        (log10(max(v, 1.0)) / log10(yTop)).toFloat()
    } else {
        (v / yTop).toFloat()
    }

    fun nearestIndex(x: Float, g: ChartGeometry): Int =
        sizes.indices.minBy { kotlin.math.abs(g.x(sizes[it] / maxN) - x) }

    val description = buildString {
        append("Pasos promedio de búsqueda según N. ")
        result.series.forEach { s ->
            val last = s.points.last()
            append("${engineShortTag(s.engineId)}: ${fmt1(last.avgSteps)} pasos con N=${last.n}. ")
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .semantics { contentDescription = description }
            .pointerInput(result) {
                detectTapGestures { offset ->
                    val g = geometry(size.width.toFloat(), size.height.toFloat(), density)
                    selectedIndex = nearestIndex(offset.x, g)
                }
            }
            .pointerInput(result) {
                detectHorizontalDragGestures { change, _ ->
                    val g = geometry(size.width.toFloat(), size.height.toFloat(), density)
                    selectedIndex = nearestIndex(change.position.x, g)
                }
            }
    ) {
        val g = geometry(size.width, size.height, density)

        // Rejilla horizontal y etiquetas del eje Y (recesivas).
        val yTicks: List<Double> = if (logScale) {
            generateSequence(1.0) { it * 10 }.takeWhile { it <= yTop }.toList()
        } else {
            (0..4).map { yTop * it / 4 }
        }
        yTicks.forEach { tick ->
            val y = g.y(yFraction(tick))
            drawLine(CineBorder.copy(alpha = 0.55f), Offset(g.left, y), Offset(g.right, y), strokeWidth = 1f)
            val label = textMeasurer.measure(compact(tick), axisStyle)
            drawText(label, topLeft = Offset(g.left - label.size.width - 6.dp.toPx(), y - label.size.height / 2f))
        }

        // Eje X: marcas "redondas" dentro de [0, maxN].
        val xStep = niceCeil(maxN / 4.0)
        var xTick = 0.0
        while (xTick <= maxN + 0.5) {
            val x = g.x((xTick / maxN).toFloat())
            val label = textMeasurer.measure(compact(xTick), axisStyle)
            val lx = (x - label.size.width / 2f).coerceIn(g.left - 4.dp.toPx(), g.right - label.size.width)
            drawText(label, topLeft = Offset(lx, g.bottom + 6.dp.toPx()))
            xTick += xStep
        }
        drawLine(CineBorder, Offset(g.left, g.bottom), Offset(g.right, g.bottom), strokeWidth = 1.dp.toPx())

        // Cruz de selección (debajo de las líneas).
        val sel = selectedIndex
        if (sel != null) {
            val x = g.x(sizes[sel] / maxN)
            drawLine(CineTextMuted, Offset(x, g.top), Offset(x, g.bottom), strokeWidth = 1.dp.toPx())
        }

        // Series: línea 2dp + marcadores de 8dp con anillo de 2dp del color de la superficie.
        result.series.forEach { series ->
            val color = engineColor(series.engineId)
            val path = Path()
            series.points.forEachIndexed { i, p ->
                val pt = Offset(g.x(p.n / maxN), g.y(yFraction(p.avgSteps)))
                if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(path, color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            series.points.forEach { p ->
                val pt = Offset(g.x(p.n / maxN), g.y(yFraction(p.avgSteps)))
                drawCircle(CineSurface, radius = 5.dp.toPx(), center = pt)
                drawCircle(color, radius = 4.dp.toPx(), center = pt)
            }
        }

        // Tooltip con todos los motores en el N seleccionado, ordenados de mayor a menor.
        if (sel != null) {
            val n = sizes[sel]
            val rows = result.series.mapNotNull { s ->
                s.points.firstOrNull { it.n == n }?.let { s.engineId to it.avgSteps }
            }.sortedByDescending { it.second }
            drawTooltip(
                title = textMeasurer.measure("N = ${String.format(Locale.US, "%,d", n)}", tipTitleStyle),
                rows = rows.map { (id, v) ->
                    engineColor(id) to textMeasurer.measure("${engineShortTag(id)}  ${fmt1(v)} p", tipStyle)
                },
                anchorX = g.x(n / maxN),
                g = g
            )
        }
    }
}

private class ChartGeometry(val left: Float, val right: Float, val top: Float, val bottom: Float) {
    fun x(fraction: Float): Float = left + fraction.coerceIn(0f, 1f) * (right - left)
    fun y(fraction: Float): Float = bottom - fraction.coerceIn(0f, 1f) * (bottom - top)
}

private fun DrawScope.drawTooltip(
    title: androidx.compose.ui.text.TextLayoutResult,
    rows: List<Pair<Color, androidx.compose.ui.text.TextLayoutResult>>,
    anchorX: Float,
    g: ChartGeometry
) {
    val pad = 8.dp.toPx()
    val dot = 8.dp.toPx()
    val gap = 6.dp.toPx()
    val lineH = rows.maxOfOrNull { it.second.size.height }?.toFloat() ?: 0f
    val contentW = max(title.size.width.toFloat(), rows.maxOfOrNull { dot + gap + it.second.size.width } ?: 0f)
    val w = contentW + pad * 2
    val h = pad * 2 + title.size.height + rows.size * lineH
    val offset = 10.dp.toPx()
    var left = anchorX + offset
    if (left + w > g.right) left = anchorX - offset - w
    left = left.coerceAtLeast(0f)
    val top = g.top

    drawRoundRect(CineSurfaceElevated, Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()))
    drawRoundRect(CineBorder, Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
    drawText(title, topLeft = Offset(left + pad, top + pad))
    var y = top + pad + title.size.height
    rows.forEach { (color, layout) ->
        drawCircle(color, radius = dot / 2, center = Offset(left + pad + dot / 2, y + lineH / 2))
        drawText(layout, topLeft = Offset(left + pad + dot + gap, y))
        y += lineH
    }
}

/** Leyenda (identidad nunca solo por color: nombre + valor en el N mayor). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScalingLegend(result: ScalingResult, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        result.series.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(14.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(engineColor(s.engineId))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${engineShortTag(s.engineId)} ${fmt1(s.points.last().avgSteps)} p",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = CineTextSecondary
                )
            }
        }
    }
}

/** Vista de tabla con todos los puntos: alternativa accesible a la gráfica. */
@Composable
fun ScalingTable(result: ScalingResult, modifier: Modifier = Modifier) {
    val cell = TextStyle(fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = CineTextPrimary)
    val head = cell.copy(color = CineTextMuted, fontWeight = FontWeight.Bold)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text("N →", style = head, modifier = Modifier.weight(1.3f))
            result.sizes.forEach { n -> Text(compact(n.toDouble()), style = head, modifier = Modifier.weight(1f)) }
        }
        HorizontalDivider(color = CineBorder)
        result.series.forEach { s ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1.3f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(engineColor(s.engineId)))
                    Spacer(Modifier.width(4.dp))
                    Text(engineShortTag(s.engineId), style = cell, maxLines = 1)
                }
                result.sizes.forEach { n ->
                    val v = s.points.firstOrNull { it.n == n }?.avgSteps
                    Text(v?.let(::fmtSteps) ?: "—", style = cell, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun niceCeil(value: Double): Double {
    if (value <= 0.0) return 1.0
    val magnitude = 10.0.pow(floor(log10(value)))
    for (m in listOf(1.0, 2.0, 2.5, 5.0, 10.0)) {
        if (value <= m * magnitude + 1e-9) return m * magnitude
    }
    return 10.0 * magnitude
}

private fun compact(v: Double): String = when {
    v >= 1_000 -> {
        val k = v / 1_000.0
        if (k == floor(k)) "${k.toInt()}k" else String.format(Locale.US, "%.1fk", k)
    }
    v == floor(v) -> v.toInt().toString()
    else -> String.format(Locale.US, "%.1f", v)
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%,.1f", v)

private fun fmtSteps(v: Double): String = if (v >= 100) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v)

// ---------------------------------------------------------------------------------------
// Diagrama de los primeros niveles de un árbol
// ---------------------------------------------------------------------------------------

/**
 * Dibuja los nodos de [nodes] (primeros [maxDepth] niveles) en su posición de árbol
 * completo: los huecos muestran dónde el árbol está desbalanceado.
 */
@Composable
fun TreeDiagram(
    nodes: List<TreeSnapshotNode>,
    maxDepth: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = CineTextPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    val byPosition = remember(nodes) { nodes.associateBy { it.depth to it.position } }
    val description = remember(nodes) {
        "Primeros $maxDepth niveles del árbol. Raíz: ${nodes.firstOrNull { it.depth == 0 }?.title ?: "vacío"}. " +
            "${nodes.size} nodos visibles de ${(1 shl maxDepth) - 1} posibles."
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height((maxDepth * 54).dp)
            .semantics { contentDescription = description }
    ) {
        if (nodes.isEmpty()) return@Canvas
        val levelH = size.height / maxDepth
        val bottomSlots = 1 shl (maxDepth - 1)
        val radius = min(15.dp.toPx(), size.width / bottomSlots / 2f - 2.dp.toPx())

        fun center(depth: Int, position: Int): Offset {
            val slots = 1 shl depth
            return Offset((position + 0.5f) / slots * size.width, levelH * (depth + 0.5f))
        }

        // Aristas primero, para que los nodos queden encima.
        nodes.forEach { node ->
            if (node.depth == 0) return@forEach
            if (byPosition[(node.depth - 1) to (node.position / 2)] == null) return@forEach
            drawLine(
                CineBorder,
                center(node.depth - 1, node.position / 2),
                center(node.depth, node.position),
                strokeWidth = 1.5.dp.toPx()
            )
        }

        nodes.forEach { node ->
            val c = center(node.depth, node.position)
            drawCircle(CineSurfaceElevated, radius = radius, center = c)
            drawCircle(color, radius = radius, center = c, style = Stroke(width = 2.dp.toPx()))
            val label = textMeasurer.measure(abbreviate(node.title), labelStyle)
            drawText(label, topLeft = Offset(c.x - label.size.width / 2f, c.y - label.size.height / 2f))
        }
    }
}

private fun abbreviate(title: String): String =
    title.trim().filter { it.isLetterOrDigit() }.take(3).uppercase(Locale.ROOT).ifEmpty { "·" }
