package com.alhan.movietreesapp.features.movies.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.engine.EngineInsertMetric
import com.alhan.movietreesapp.features.movies.domain.engine.EngineSearchMetric
import com.alhan.movietreesapp.ui.theme.*
import java.util.Locale

/**
 * Color de identidad de cada motor, fijo y en el orden de [EngineId] (nunca por ranking).
 * Paleta categórica validada sobre CineSurface (#1F242A): banda de luminosidad, croma,
 * separación para daltonismo (ΔE ≥ 10 entre vecinos) y contraste ≥ 3:1.
 * Antes BST (#4ADE80) y Hash Propio (#00E054) eran prácticamente el mismo verde.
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

@Composable
fun CineBenchBrandMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Classic 3-dot Letterboxd-inspired mark in Orange / Green / Blue
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(CineOrange))
            Box(Modifier.size(9.dp).clip(CircleShape).background(CineGreen))
            Box(Modifier.size(9.dp).clip(CircleShape).background(CineBlue))
        }
        Text(
            text = "CineBench",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = CineTextPrimary,
            letterSpacing = (-0.5).sp
        )
    }
}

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
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = CineTextSecondary,
            letterSpacing = 1.1.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColor
                )
            }
        }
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
    val bg = if (selected) accentColor.copy(alpha = 0.18f) else CineSurfaceElevated
    val border = if (selected) accentColor else CineBorder
    val textColor = if (selected) accentColor else CineTextSecondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun TelemetrySearchBars(
    metrics: List<EngineSearchMetric>,
    modifier: Modifier = Modifier
) {
    if (metrics.isEmpty()) return
    val maxSteps = metrics.filter { it.stepsMeasured }.maxOfOrNull { it.steps }?.coerceAtLeast(1) ?: 1

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        metrics.forEachIndexed { index, metric ->
            val prefix = if (index == 0) "⚡ " else ""
            TelemetryBarRow(
                label = "$prefix${metric.displayName}",
                bigO = metric.bigOLabel,
                stepsText = formatSteps(metric.steps, metric.stepsMeasured),
                timeText = formatDurationNs(metric.timeNs),
                fraction = if (metric.stepsMeasured) metric.steps.toFloat() / maxSteps else null,
                color = engineColor(metric.engineId)
            )
        }
        BlackBoxFootnote(show = metrics.any { !it.stepsMeasured })
    }
}

@Composable
private fun BlackBoxFootnote(show: Boolean) {
    if (!show) return
    Text(
        text = "n/d: HashMap nativo es caja negra (sus colisiones internas no son observables); compáralo solo por tiempo.",
        style = MaterialTheme.typography.labelSmall,
        color = CineTextMuted
    )
}

@Composable
fun TelemetryInsertBars(
    metrics: List<EngineInsertMetric>,
    modifier: Modifier = Modifier
) {
    if (metrics.isEmpty()) return
    val maxSteps = metrics.filter { it.stepsMeasured }.maxOfOrNull { it.steps }?.coerceAtLeast(1) ?: 1

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        metrics.forEach { metric ->
            // El rehash se reporta aparte: no infla los pasos de la inserción.
            val rehashTag = if (metric.rehashed) " · REHASH (+${metric.rehashSteps} reubicados)" else ""
            TelemetryBarRow(
                label = "${metric.displayName}$rehashTag",
                bigO = metric.bigOLabel,
                stepsText = formatSteps(metric.steps, metric.stepsMeasured),
                timeText = formatDurationNs(metric.timeNs),
                fraction = if (metric.stepsMeasured) metric.steps.toFloat() / maxSteps else null,
                color = engineColor(metric.engineId)
            )
        }
        BlackBoxFootnote(show = metrics.any { !it.stepsMeasured })
    }
}

/** [fraction] null = pasos no observables: se dibuja solo el riel, sin barra. */
@Composable
private fun TelemetryBarRow(
    label: String,
    bigO: String,
    stepsText: String,
    timeText: String,
    fraction: Float?,
    color: Color
) {
    val animated by animateFloatAsState(
        targetValue = fraction?.coerceIn(0.03f, 1f) ?: 0f,
        label = "telemetry_bar"
    )
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = CineTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$stepsText · $timeText",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = CineTextPrimary
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animated)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
            Text(
                text = bigO,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = CineTextMuted
            )
        }
    }
}
