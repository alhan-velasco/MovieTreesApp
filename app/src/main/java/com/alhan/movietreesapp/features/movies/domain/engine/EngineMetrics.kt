package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie

data class HashTableTelemetry(
    val size: Int,
    val capacity: Int,
    val loadFactor: Double,
    val maxLoadFactor: Double,
    val totalCollisions: Int,
    val longestBucket: Int,
    val occupiedBuckets: Int,
    val rehashCount: Int
)

data class EngineBuildMetric(
    val engineId: EngineId,
    val displayName: String,
    val timeNs: Long
) {
    val timeMs: Double get() = timeNs / 1_000_000.0
}

data class EngineSearchMetric(
    val engineId: EngineId,
    val displayName: String,
    val bigOLabel: String,
    val foundMovie: Movie?,
    val steps: Int,
    val timeNs: Long,
    /** false si el motor es de caja negra y [steps] no significa nada. */
    val stepsMeasured: Boolean = true
) {
    val timeMs: Double get() = timeNs / 1_000_000.0
}

data class EngineInsertMetric(
    val engineId: EngineId,
    val displayName: String,
    val bigOLabel: String,
    val steps: Int,
    val timeNs: Long,
    /** Elementos reubicados por un rehash durante esta inserción (0 = no hubo rehash). */
    val rehashSteps: Int = 0,
    val stepsMeasured: Boolean = true
) {
    val timeMs: Double get() = timeNs / 1_000_000.0
    val rehashed: Boolean get() = rehashSteps > 0
}

data class EngineStats(
    val engineId: EngineId,
    val displayName: String,
    val itemCount: Int,
    val height: Int? = null,
    val theoreticalLog2N: Double? = null,
    val hashTelemetry: HashTableTelemetry? = null,
    val summary: String
)

/**
 * Resultado de la suite batch para un motor. Pasos: mínimo (Ω), promedio (Θ) y
 * máximo (O). Tiempos: mediana y p95 son más robustos al ruido (GC, planificador)
 * que el mínimo o el máximo aislados.
 */
data class BatchEngineSummary(
    val engineId: EngineId,
    val displayName: String,
    val bigOLabel: String,
    val queryCount: Int,
    val stepsMeasured: Boolean,
    val minSteps: Int,
    val avgSteps: Double,
    val maxSteps: Int,
    val minTimeNs: Long,
    val medianTimeNs: Long,
    val p95TimeNs: Long,
    val maxTimeNs: Long,
    val avgTimeNs: Double,
    val totalTimeNs: Long
) {
    val totalTimeMs: Double get() = totalTimeNs / 1_000_000.0
}

/** Un punto (N, pasos promedio) de la curva de crecimiento de un motor. */
data class ScalingPoint(val n: Int, val avgSteps: Double)

data class ScalingSeries(
    val engineId: EngineId,
    val displayName: String,
    val bigOLabel: String,
    val points: List<ScalingPoint>
)

data class ScalingResult(
    val sizes: List<Int>,
    val queriesPerSize: Int,
    val series: List<ScalingSeries>,
    val totalTimeNs: Long
)

/**
 * Orden de ranking común: primero los motores con pasos observables (por pasos y luego
 * tiempo), al final los de caja negra (por tiempo).
 */
object EngineRanking {
    val search: Comparator<EngineSearchMetric> =
        compareBy<EngineSearchMetric> { !it.stepsMeasured }
            .thenBy { if (it.stepsMeasured) it.steps else 0 }
            .thenBy { it.timeNs }

    val insert: Comparator<EngineInsertMetric> =
        compareBy<EngineInsertMetric> { !it.stepsMeasured }
            .thenBy { if (it.stepsMeasured) it.steps else 0 }
            .thenBy { it.timeNs }

    val batch: Comparator<BatchEngineSummary> =
        compareBy<BatchEngineSummary> { !it.stepsMeasured }
            .thenBy { if (it.stepsMeasured) it.avgSteps else 0.0 }
            .thenBy { it.medianTimeNs }
}
