package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Mide cómo crecen los pasos de búsqueda con N: para cada tamaño construye motores NUEVOS
 * (con [engineFactories]) sobre un subconjunto aleatorio del catálogo y promedia los pasos
 * de [queriesPerSize] búsquedas de títulos existentes.
 *
 * Usa pasos y no tiempo a propósito: los pasos son deterministas y muestran la forma de la
 * curva (constante, logarítmica, lineal) sin ruido del dispositivo. Los motores de caja
 * negra ([SearchEngineStrategy.countsSteps] = false) se omiten.
 */
class ScalingBenchmark(
    private val engineFactories: List<() -> SearchEngineStrategy>,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend fun run(
        movies: List<Movie>,
        sizes: List<Int> = defaultSizes(movies.size),
        queriesPerSize: Int = DEFAULT_QUERIES_PER_SIZE,
        seed: Long = DEFAULT_SEED
    ): ScalingResult = withContext(workerDispatcher) {
        val start = System.nanoTime()
        val validSizes = sizes.filter { it in 1..movies.size }.distinct().sorted()
        val shuffled = movies.shuffled(Random(seed))

        val pointsByEngine = LinkedHashMap<EngineId, MutableList<ScalingPoint>>()
        val meta = LinkedHashMap<EngineId, Pair<String, String>>()

        for (n in validSizes) {
            val subset = shuffled.subList(0, n)
            val random = Random(seed + n)
            val queries = List(queriesPerSize) { subset[random.nextInt(n)].title }

            for (factory in engineFactories) {
                ensureActive()
                val engine = factory()
                if (!engine.countsSteps) continue
                engine.build(subset)
                var sum = 0L
                for (q in queries) sum += engine.search(q).second
                pointsByEngine.getOrPut(engine.id) { ArrayList() }
                    .add(ScalingPoint(n, sum.toDouble() / queries.size))
                meta[engine.id] = engine.displayName to engine.searchBigO
                engine.clear()
            }
        }

        ScalingResult(
            sizes = validSizes,
            queriesPerSize = queriesPerSize,
            series = pointsByEngine.map { (id, points) ->
                val (name, bigO) = meta.getValue(id)
                ScalingSeries(id, name, bigO, points)
            }.sortedBy { it.engineId.ordinal },
            totalTimeNs = System.nanoTime() - start
        )
    }

    companion object {
        const val DEFAULT_QUERIES_PER_SIZE = 200
        const val DEFAULT_SEED = 42L

        fun defaultSizes(total: Int): List<Int> =
            (listOf(250, 500, 1_000, 2_500, 5_000) + total).filter { it in 1..total }.distinct().sorted()
    }
}
