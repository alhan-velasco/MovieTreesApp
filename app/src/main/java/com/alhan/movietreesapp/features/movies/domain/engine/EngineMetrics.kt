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
    val timeNs: Long
) {
    val timeMs: Double get() = timeNs / 1_000_000.0
}

data class EngineInsertMetric(
    val engineId: EngineId,
    val displayName: String,
    val bigOLabel: String,
    val steps: Int,
    val timeNs: Long,
    val rehashed: Boolean = false
) {
    val timeMs: Double get() = timeNs / 1_000_000.0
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

data class BatchEngineSummary(
    val engineId: EngineId,
    val displayName: String,
    val bigOLabel: String,
    val queryCount: Int,
    val minSteps: Int,
    val avgSteps: Double,
    val maxSteps: Int,
    val minTimeNs: Long,
    val avgTimeNs: Double,
    val maxTimeNs: Long,
    val totalTimeNs: Long
) {
    val totalTimeMs: Double get() = totalTimeNs / 1_000_000.0
}
