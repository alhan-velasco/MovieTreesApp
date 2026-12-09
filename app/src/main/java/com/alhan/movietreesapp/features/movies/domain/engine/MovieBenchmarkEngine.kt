package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.tree.TreeInspectable
import com.alhan.movietreesapp.features.movies.domain.tree.TreeSnapshotNode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.system.measureNanoTime

/**
 * Coordina la ejecución sobre todos los [SearchEngineStrategy] registrados.
 *
 * Dos modos de medición, a propósito:
 *  - Operaciones interactivas (build / search / insert / delete): en paralelo con
 *    [async] + [awaitAll]. Responden rápido y los PASOS son exactos; los TIEMPOS de una
 *    sola operación son orientativos (los motores compiten por los núcleos).
 *  - [runBatchBenchmark]: secuencial, un motor a la vez, con calentamiento previo para
 *    que el JIT de ART compile el código antes de cronometrar, y reportando mediana/p95.
 *    Esta es la medición de tiempos que vale la pena comparar.
 */
class MovieBenchmarkEngine(
    private val engines: List<SearchEngineStrategy>,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val warmupQueries: Int = DEFAULT_WARMUP_QUERIES
) {
    /** Evita que el compilador elimine búsquedas cuyo resultado no se usa. */
    @Volatile
    private var blackhole: Int = 0

    val engineCount: Int get() = engines.size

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
                    timeNs = timeNs,
                    stepsMeasured = engine.countsSteps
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
                    rehashSteps = engine.lastInsertRehashCost(),
                    stepsMeasured = engine.countsSteps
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
     * Ejecuta [queries] sobre cada motor, uno tras otro, y calcula cotas de pasos
     * (Ω mínimo, Θ promedio, O máximo) y de tiempo (mín, mediana, p95, máx).
     */
    suspend fun runBatchBenchmark(queries: List<String>): List<BatchEngineSummary> =
        withContext(workerDispatcher) {
            if (queries.isEmpty()) return@withContext emptyList()
            val warmup = queries.take(warmupQueries)

            engines.map { engine ->
                ensureActive()

                // Calentamiento: mismas rutas de código, sin cronometrar.
                var sink = 0
                for (query in warmup) sink += engine.search(query).second
                blackhole = blackhole xor sink

                val times = LongArray(queries.size)
                var minSteps = Int.MAX_VALUE
                var maxSteps = 0
                var sumSteps = 0L

                for ((i, query) in queries.withIndex()) {
                    val start = System.nanoTime()
                    val result = engine.search(query)
                    times[i] = System.nanoTime() - start

                    val steps = result.second
                    if (steps < minSteps) minSteps = steps
                    if (steps > maxSteps) maxSteps = steps
                    sumSteps += steps
                    if (result.first != null) sink++
                }
                blackhole = blackhole xor sink

                val total = times.sum()
                times.sort()
                BatchEngineSummary(
                    engineId = engine.id,
                    displayName = engine.displayName,
                    bigOLabel = engine.searchBigO,
                    queryCount = queries.size,
                    stepsMeasured = engine.countsSteps,
                    minSteps = minSteps,
                    avgSteps = sumSteps.toDouble() / queries.size,
                    maxSteps = maxSteps,
                    minTimeNs = times.first(),
                    medianTimeNs = percentile(times, 0.50),
                    p95TimeNs = percentile(times, 0.95),
                    maxTimeNs = times.last(),
                    avgTimeNs = total.toDouble() / queries.size,
                    totalTimeNs = total
                )
            }.sortedWith(EngineRanking.batch)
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

    /** Primeros [maxDepth] niveles de los árboles ordenados (BST y AVL) para dibujarlos. */
    fun treeSnapshots(maxDepth: Int): Map<EngineId, List<TreeSnapshotNode>> =
        engines.filter { it.id == EngineId.BST_ORDERED || it.id == EngineId.AVL_BALANCED }
            .filterIsInstance<TreeInspectable>()
            .associate { (it as SearchEngineStrategy).id to it.snapshot(maxDepth) }

    fun hashTelemetry(): HashTableTelemetry? =
        engines.filterIsInstance<CustomHashTableEngine>().firstOrNull()?.telemetry()

    fun allStats(): List<EngineStats> = engines.map { it.stats() }

    companion object {
        const val DEFAULT_WARMUP_QUERIES = 200

        /** Percentil por rango más cercano sobre un arreglo YA ordenado. */
        internal fun percentile(sorted: LongArray, p: Double): Long {
            if (sorted.isEmpty()) return 0L
            val rank = kotlin.math.ceil(p * sorted.size).toInt().coerceIn(1, sorted.size)
            return sorted[rank - 1]
        }
    }
}
