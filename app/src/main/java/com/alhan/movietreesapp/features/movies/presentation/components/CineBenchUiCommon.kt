package com.alhan.movietreesapp.features.movies.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.engine.EngineInsertMetric
import com.alhan.movietreesapp.features.movies.domain.engine.EngineSearchMetric
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale

// =======================================================================================
// Identidad de motores y formato de métricas
// =======================================================================================

/**
 * Color de identidad de cada motor, fijo y en el orden de [EngineId] (nunca por ranking).
 * Paleta categórica validada sobre #121518 y #1A1F25: banda de luminosidad, croma,
 * separación para daltonismo (ΔE ≥ 10 entre vecinos) y contraste ≥ 3:1.
 */
fun engineColor(engineId: EngineId): Color = when (engineId) {
    EngineId.CUSTOM_HASH -> Color(0xFF338CED)  // azul
    EngineId.NATIVE_HASH -> Color(0xFFE76624)  // naranja
    EngineId.BST_ORDERED -> Color(0xFF00A888)  // aqua
    EngineId.AVL_BALANCED -> Color(0xFFD28E05) // amarillo
    EngineId.TREE_STACK -> Color(0xFFE24D8B)   // magenta
    EngineId.TREE_QUEUE -> Color(0xFF0AAC23)   // verde
    EngineId.RAW_LIST -> Color(0xFF9887EF)     // violeta
}

fun engineShortTag(engineId: EngineId): String = when (engineId) {
    EngineId.CUSTOM_HASH -> "Hash Propio"
    EngineId.NATIVE_HASH -> "HashMap"
    EngineId.BST_ORDERED -> "BST"
    EngineId.AVL_BALANCED -> "AVL"
    EngineId.TREE_STACK -> "Árbol Pila"
    EngineId.TREE_QUEUE -> "Árbol Cola"
    EngineId.RAW_LIST -> "Lista"
}

/** "12 p", o "n/d" para motores de caja negra cuyos pasos no son observables. */
fun formatSteps(steps: Int, measured: Boolean): String = if (measured) "$steps p" else "n/d"

fun formatDurationNs(ns: Long): String {
    return when {
        ns <= 0L -> "0 ns"
        ns < 1_000L -> "$ns ns"
        ns < 1_000_000L -> String.format(Locale.US, "%.1f µs", ns / 1_000.0)
        else -> String.format(Locale.US, "%.2f ms", ns / 1_000_000.0)
    }
}

fun formatDurationMs(ms: Double): String {
    return when {
        ms <= 0.0 -> "0 ms"
        ms < 0.001 -> String.format(Locale.US, "%.0f ns", ms * 1_000_000.0)
        ms < 1.0 -> String.format(Locale.US, "%.1f µs", ms * 1_000.0)
        else -> String.format(Locale.US, "%.2f ms", ms)
    }
}

fun formatCount(value: Long): String = String.format(Locale.US, "%,d", value)

// =======================================================================================
// Primitivas de diseño
// =======================================================================================

val CardShape = RoundedCornerShape(16.dp)
val ControlShape = RoundedCornerShape(14.dp)

/** Superficie base: fondo apenas elevado + borde fino de 1dp. Sin sombras. */
@Composable
fun CineCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 18.dp,
    spacing: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CineSurface)
            .border(1.dp, CineBorder, CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

@Composable
fun CineBenchBrandMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(CineOrange))
            Box(Modifier.size(7.dp).clip(CircleShape).background(CineGreen))
            Box(Modifier.size(7.dp).clip(CircleShape).background(CineBlue))
        }
        Text(
            text = "CineBench",
            style = MaterialTheme.typography.titleLarge,
            color = CineTextPrimary
        )
    }
}

/** Encabezado de página: título grande + subtítulo opcional + acción a la derecha. */
@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = CineTextSecondary)
            }
        }
        trailing?.invoke()
    }
}

/**
 * Encabezado de sección discreto: versalitas en gris y, a la derecha, un dato en mono.
 * [badgeColor] solo tiñe un punto de 6dp: el texto conserva el gris neutro.
 */
@Composable
fun CineSectionHeader(
    title: String,
    badge: String? = null,
    badgeColor: Color = CineGreen,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = CineType.overline,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(badgeColor))
                Spacer(Modifier.width(6.dp))
                Text(text = badge, style = CineType.monoSmall, maxLines = 1)
            }
        }
    }
}

/** Píldora sutil para un dato puntual (p. ej. tiempo de ejecución). */
@Composable
fun MetricPill(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = CineGreen
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
        Spacer(Modifier.width(6.dp))
        Text(text = text, style = CineType.mono.copy(color = CineTextPrimary), maxLines = 1)
    }
}

@Composable
fun CineFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color = CineGreen,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accentColor.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, if (selected) accentColor.copy(alpha = 0.55f) else CineBorder, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) CineTextPrimary else CineTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = CineGreen
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = ControlShape,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = CineBackground,
            disabledContainerColor = CineSurfaceElevated,
            disabledContentColor = CineTextMuted
        ),
        modifier = modifier
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = CineTextPrimary
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = ControlShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CineBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = color,
            disabledContentColor = CineTextMuted
        ),
        modifier = modifier
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Botón de texto pequeño, para acciones secundarias dentro de tarjetas. */
@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    color: Color = CineGreen,
    enabled: Boolean = true
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) color else CineTextMuted,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

/** Barra horizontal delgada con extremo redondeado. [fraction] null = solo el riel. */
@Composable
fun ThinBar(
    fraction: Float?,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp
) {
    val animated by animateFloatAsState(
        targetValue = fraction?.coerceIn(0.02f, 1f) ?: 0f,
        animationSpec = tween(450),
        label = "thin_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(CineSurfaceElevated)
    ) {
        if (fraction != null) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

/** Tarjeta KPI: etiqueta pequeña, número grande en mono, nota opcional. */
@Composable
fun KpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    caption: String? = null,
    accent: Color? = null,
    footer: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(CineSurface)
            .border(1.dp, CineBorder, CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (accent != null) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = CineTextSecondary, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = CineType.kpi, maxLines = 1)
            if (unit != null) {
                Spacer(Modifier.width(4.dp))
                Text(unit, style = CineType.monoSmall, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        if (caption != null) {
            Text(caption, style = MaterialTheme.typography.bodySmall, color = CineTextMuted, maxLines = 2)
        }
        footer?.invoke()
    }
}

/** Anillo de progreso minimalista (p. ej. factor de carga). */
@Composable
fun ProgressRing(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = 6.dp
) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(600), label = "ring")
    Canvas(modifier) {
        val s = stroke.toPx()
        val d = size.minDimension - s
        val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        drawArc(CineSurfaceElevated, 0f, 360f, false, topLeft, Size(d, d), style = Stroke(s))
        drawArc(color, -90f, 360f * animated, false, topLeft, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
    }
}

@Composable
fun EngineDot(engineId: EngineId, size: Dp = 8.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(engineColor(engineId)))
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(CineBorder.copy(alpha = 0.6f)))
}

// =======================================================================================
// Benchmark en vivo: filas delgadas, ordenadas de más rápido a más lento
// =======================================================================================

/** Una fila del ranking. [fraction] null = motor sin pasos observables (solo el riel). */
data class BenchRow(
    val engineId: EngineId,
    val name: String,
    val bigO: String,
    val stepsText: String,
    val timeText: String,
    val fraction: Float?,
    val note: String? = null
)

/**
 * Lista de motores con barras finas. El primero (ganador) va en verde esmeralda; el resto en
 * gris neutro para no saturar. La identidad de cada motor la da un punto de su color.
 */
@Composable
fun BenchmarkBars(rows: List<BenchRow>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEachIndexed { index, row ->
            val winner = index == 0
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EngineDot(row.engineId, 7.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = if (winner) FontWeight.SemiBold else FontWeight.Normal)) {
                                append(row.name)
                            }
                            withStyle(SpanStyle(color = CineTextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)) {
                                append("  ")
                                append(row.bigO)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CineTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${row.stepsText} · ${row.timeText}",
                        style = CineType.mono.copy(color = if (winner) CineGreen else CineTextSecondary),
                        maxLines = 1
                    )
                }
                ThinBar(
                    fraction = row.fraction,
                    color = if (winner) CineGreen else CineTextSecondary.copy(alpha = 0.45f),
                    height = 3.dp
                )
                if (row.note != null) {
                    Text(row.note, style = CineType.monoSmall.copy(color = CineOrange))
                }
            }
        }
    }
}

@Composable
fun BlackBoxFootnote(show: Boolean) {
    if (!show) return
    Text(
        text = "n/d · HashMap nativo es caja negra: compáralo solo por tiempo.",
        style = MaterialTheme.typography.bodySmall,
        color = CineTextMuted
    )
}

fun searchRows(metrics: List<EngineSearchMetric>): List<BenchRow> {
    val maxSteps = metrics.filter { it.stepsMeasured }.maxOfOrNull { it.steps }?.coerceAtLeast(1) ?: 1
    return metrics.map {
        BenchRow(
            engineId = it.engineId,
            name = it.displayName,
            bigO = it.bigOLabel,
            stepsText = formatSteps(it.steps, it.stepsMeasured),
            timeText = formatDurationNs(it.timeNs),
            fraction = if (it.stepsMeasured) it.steps.toFloat() / maxSteps else null
        )
    }
}

fun insertRows(metrics: List<EngineInsertMetric>): List<BenchRow> {
    val maxSteps = metrics.filter { it.stepsMeasured }.maxOfOrNull { it.steps }?.coerceAtLeast(1) ?: 1
    return metrics.map {
        BenchRow(
            engineId = it.engineId,
            name = it.displayName,
            bigO = it.bigOLabel,
            stepsText = formatSteps(it.steps, it.stepsMeasured),
            timeText = formatDurationNs(it.timeNs),
            fraction = if (it.stepsMeasured) it.steps.toFloat() / maxSteps else null,
            // El rehash se reporta aparte: no infla los pasos de la inserción.
            note = if (it.rehashed) "rehash · +${it.rehashSteps} reubicados" else null
        )
    }
}

@Composable
fun TelemetrySearchBars(metrics: List<EngineSearchMetric>, modifier: Modifier = Modifier) {
    if (metrics.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BenchmarkBars(searchRows(metrics))
        BlackBoxFootnote(metrics.any { !it.stepsMeasured })
    }
}

@Composable
fun TelemetryInsertBars(metrics: List<EngineInsertMetric>, modifier: Modifier = Modifier) {
    if (metrics.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BenchmarkBars(insertRows(metrics))
        BlackBoxFootnote(metrics.any { !it.stepsMeasured })
    }
}
