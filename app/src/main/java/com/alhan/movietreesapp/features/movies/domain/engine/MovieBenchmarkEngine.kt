package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlin.system.measureNanoTime

/**
 * Coordinates simultaneous execution across all registered [SearchEngineStrategy] instances
 * using structured concurrency ([async] + [awaitAll]).
 */
class MovieBenchmarkEngine(
    private val engines: List<SearchEngineStrategy>,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend fun buildAll(movies: List<Movie>): List<EngineBuildMetric> = coroutineScope {
        engines.map { engine ->
            async(workerDispatcher) {
                val timeNs = measureNanoTime {
                    engine.build(movies)
                }
                EngineBuildMetric(
                    engineId = engine.id,
                    displayName = engine.displayName,
                    timeNs = timeNs
                )
            }
        }.awaitAll()
    }

    suspend fun searchAll(title: String): List<EngineSearchMetric> = coroutineScope {
        engines.map { engine ->
            async(workerDispatcher) {
                var result: Pair<Movie?, Int>
                val timeNs = measureNanoTime {
                    result = engine.search(title)
                }
                EngineSearchMetric(
                    engineId = engine.id,
                    displayName = engine.displayName,
                    bigOLabel = engine.searchBigO,
                    foundMovie = result.first,
                    steps = result.second,
                    timeNs = timeNs
                )
            }
        }.awaitAll()
    }

    suspend fun insertAll(movie: Movie): List<EngineInsertMetric> = coroutineScope {
        engines.map { engine ->
            async(workerDispatcher) {
                var steps: Int
                val timeNs = measureNanoTime {
                    steps = engine.insert(movie)
                }
                EngineInsertMetric(
                    engineId = engine.id,
                    displayName = engine.displayName,
                    bigOLabel = engine.insertBigO,
                    steps = steps,
                    timeNs = timeNs,
                    rehashed = engine.didLastInsertRehash()
                )
            }
        }.awaitAll()
    }

    suspend fun deleteAll(title: String): Boolean = coroutineScope {
        engines.map { engine ->
            async(workerDispatcher) {
                engine.delete(title)
            }
        }.awaitAll().any { it }
    }

    /**
     * Executes a batch of [queries] across every engine in parallel and computes
     * Best (Omega), Average (Theta), and Worst (O) step & latency bounds.
     */
    suspend fun runBatchBenchmark(queries: List<String>): List<BatchEngineSummary> = coroutineScope {
        if (queries.isEmpty()) return@coroutineScope emptyList()
        engines.map { engine ->
            async(workerDispatcher) {
                var minSteps = Int.MAX_VALUE
                var maxSteps = 0
                var sumSteps = 0L
                var minTimeNs = Long.MAX_VALUE
                var maxTimeNs = 0L
                var totalTimeNs = 0L

                for (query in queries) {
                    var result: Pair<Movie?, Int>
                    val elapsed = measureNanoTime {
                        result = engine.search(query)
                    }
                    val steps = result.second
                    if (steps < minSteps) minSteps = steps
                    if (steps > maxSteps) maxSteps = steps
                    sumSteps += steps
                    if (elapsed < minTimeNs) minTimeNs = elapsed
                    if (elapsed > maxTimeNs) maxTimeNs = elapsed
                    totalTimeNs += elapsed
                }

                BatchEngineSummary(
                    engineId = engine.id,
                    displayName = engine.displayName,
                    bigOLabel = engine.searchBigO,
                    queryCount = queries.size,
                    minSteps = if (minSteps == Int.MAX_VALUE) 0 else minSteps,
                    avgSteps = sumSteps.toDouble() / queries.size,
                    maxSteps = maxSteps,
                    minTimeNs = if (minTimeNs == Long.MAX_VALUE) 0L else minTimeNs,
                    avgTimeNs = totalTimeNs.toDouble() / queries.size,
                    maxTimeNs = maxTimeNs,
                    totalTimeNs = totalTimeNs
                )
            }
        }.awaitAll().sortedBy { it.avgSteps }
    }

    fun inOrderCatalog(): Pair<List<Movie>, Long> {
        val bst = engines.filterIsInstance<TreeEngine>()
            .firstOrNull { it.id == EngineId.BST_ORDERED }
            ?: return Pair(emptyList(), 0L)
        var movies: List<Movie> = emptyList()
        val timeNs = measureNanoTime {
            movies = bst.inOrderMovies()
        }
        return Pair(movies, timeNs)
    }

    fun hashTelemetry(): HashTableTelemetry? =
        engines.filterIsInstance<CustomHashTableEngine>().firstOrNull()?.telemetry()

    fun allStats(): List<EngineStats> = engines.map { it.stats() }
}
