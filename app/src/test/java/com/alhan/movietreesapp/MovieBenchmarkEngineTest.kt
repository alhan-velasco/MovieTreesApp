package com.alhan.movietreesapp

import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.engine.MovieBenchmarkEngine
import com.alhan.movietreesapp.features.movies.domain.engine.ScalingBenchmark
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.domain.sort.MovieSorter
import com.alhan.movietreesapp.features.movies.domain.structures.MovieQueue
import com.alhan.movietreesapp.features.movies.domain.structures.MovieStack
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MovieBenchmarkEngineTest {

    private val engineCount = TestMovies.engineFactories.size

    private fun createEngine(): MovieBenchmarkEngine =
        MovieBenchmarkEngine(TestMovies.engineFactories.map { it() }, warmupQueries = 5)

    @Test
    fun `buildAll and searchAll find the same movie across all engines`() = runBlocking {
        val engine = createEngine()
        val builds = engine.buildAll(TestMovies.sample())
        assertEquals(engineCount, builds.size)

        val results = engine.searchAll("  zoolander ")
        assertEquals(engineCount, results.size)
        results.forEach { metric ->
            assertNotNull("Expected ${metric.engineId} to find Zoolander", metric.foundMovie)
            assertEquals(6L, metric.foundMovie?.id)
            if (metric.stepsMeasured) assertTrue(metric.steps > 0)
        }
    }

    @Test
    fun `native hashmap reports its steps as not measured instead of a fake constant`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(TestMovies.sample())
        val byId = engine.searchAll("Dune").associateBy { it.engineId }
        assertFalse(byId.getValue(EngineId.NATIVE_HASH).stepsMeasured)
        assertTrue(byId.filterKeys { it != EngineId.NATIVE_HASH }.values.all { it.stepsMeasured })
    }

    @Test
    fun `insertAll and deleteAll synchronize all engines`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(TestMovies.sample())

        val newMovie = Movie(99L, "Blade Runner", 70.0, 8.2, 900, "1982-06-25")
        assertEquals(engineCount, engine.insertAll(newMovie).size)
        assertTrue(engine.searchAll("Blade Runner").all { it.foundMovie?.id == 99L })

        assertTrue(engine.deleteAll("Blade Runner"))
        assertTrue(engine.searchAll("Blade Runner").all { it.foundMovie == null })
        assertTrue(engine.allStats().all { it.itemCount == 6 })
    }

    @Test
    fun `all engines hold the same item count after build`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(TestMovies.sequential(500))
        val counts = engine.allStats().map { it.itemCount }.distinct()
        assertEquals(listOf(500), counts)
    }

    @Test
    fun `hash and balanced trees use fewer steps than linear scan`() = runBlocking {
        val movies = TestMovies.sequential(300).shuffled(java.util.Random(42))
        val engine = createEngine()
        engine.buildAll(movies)

        val results = engine.searchAll("Movie 0299").associateBy { it.engineId }
        val hashSteps = results.getValue(EngineId.CUSTOM_HASH).steps
        val bstSteps = results.getValue(EngineId.BST_ORDERED).steps
        val avlSteps = results.getValue(EngineId.AVL_BALANCED).steps
        val listSteps = results.getValue(EngineId.RAW_LIST).steps

        assertNull(engine.searchAll("NonExistentMovie").first().foundMovie)
        assertTrue("Expected Hash ($hashSteps) <= BST ($bstSteps)", hashSteps <= bstSteps)
        assertTrue("Expected BST ($bstSteps) < Linear ($listSteps)", bstSteps < listSteps)
        // Cota AVL: h < 1.45·log₂(N + 2) ≈ 11.9 para N = 300.
        assertTrue("Expected AVL ($avlSteps) <= 11 for N=300", avlSteps <= 11)
    }

    @Test
    fun `batch benchmark computes consistent bounds and percentiles`() = runBlocking {
        val movies = TestMovies.sequential(200)
        val engine = createEngine()
        engine.buildAll(movies)

        val batch = engine.runBatchBenchmark(movies.take(50).map { it.title })
        assertEquals(engineCount, batch.size)
        batch.forEach { s ->
            assertTrue(s.minSteps <= s.avgSteps && s.avgSteps <= s.maxSteps)
            assertTrue(s.minTimeNs <= s.medianTimeNs)
            assertTrue(s.medianTimeNs <= s.p95TimeNs)
            assertTrue(s.p95TimeNs <= s.maxTimeNs)
        }
        // Los de caja negra van al final del ranking.
        assertEquals(EngineId.NATIVE_HASH, batch.last().engineId)
        assertTrue(engine.runBatchBenchmark(emptyList()).isEmpty())
    }

    @Test
    fun `percentile uses nearest rank`() {
        val sorted = longArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        assertEquals(5L, MovieBenchmarkEngine.percentile(sorted, 0.50))
        assertEquals(10L, MovieBenchmarkEngine.percentile(sorted, 0.95))
        assertEquals(1L, MovieBenchmarkEngine.percentile(sorted, 0.0))
        assertEquals(0L, MovieBenchmarkEngine.percentile(LongArray(0), 0.5))
    }

    @Test
    fun `insert metrics report rehash cost separately from insert steps`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(TestMovies.sequential(12)) // capacidad 16 -> próximo insert cruza α=0.75

        val metric = engine.insertAll(TestMovies.movie(1000L, "Trigger Rehash"))
            .first { it.engineId == EngineId.CUSTOM_HASH }
        assertTrue(metric.rehashed)
        assertEquals(12, metric.rehashSteps)
        assertTrue("Insert steps should exclude rehash work", metric.steps <= 3)
    }

    @Test
    fun `bst inOrderCatalog returns alphabetical order without sorting`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(TestMovies.sample())
        val (inOrder, _) = engine.inOrderCatalog()
        assertEquals(
            listOf("Avatar", "Dune", "Inception", "Interstellar", "Matrix", "Zoolander"),
            inOrder.map { it.title }
        )
    }

    @Test
    fun `tree snapshots cover bst and avl only`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(TestMovies.sequential(31))
        val snaps = engine.treeSnapshots(4)
        assertEquals(setOf(EngineId.BST_ORDERED, EngineId.AVL_BALANCED), snaps.keys)
        assertEquals(15, snaps.getValue(EngineId.AVL_BALANCED).size) // AVL lleno en 4 niveles
        assertEquals(4, snaps.getValue(EngineId.BST_ORDERED).size)   // BST secuencial = cadena
    }

    @Test
    fun `scaling benchmark shows constant, logarithmic and linear growth`() = runBlocking {
        val movies = TestMovies.sequential(2_000)
        val result = ScalingBenchmark(TestMovies.engineFactories)
            .run(movies, sizes = listOf(100, 1_000, 2_000), queriesPerSize = 100)

        assertEquals(listOf(100, 1_000, 2_000), result.sizes)
        assertFalse(result.series.any { it.engineId == EngineId.NATIVE_HASH })
        val bySeries = result.series.associate { s -> s.engineId to s.points.map { it.avgSteps } }

        val list = bySeries.getValue(EngineId.RAW_LIST)
        assertTrue("List grows ~linearly: $list", list[2] / list[0] > 10.0)
        val avl = bySeries.getValue(EngineId.AVL_BALANCED)
        assertTrue("AVL grows ~logarithmically: $avl", avl[2] / avl[0] < 2.5)
        val hash = bySeries.getValue(EngineId.CUSTOM_HASH)
        assertTrue("Hash stays ~constant: $hash", hash.all { it < 3.0 })
    }

    @Test
    fun `scaling benchmark ignores sizes larger than the catalog`() = runBlocking {
        val result = ScalingBenchmark(TestMovies.engineFactories)
            .run(TestMovies.sequential(50), sizes = listOf(10, 50, 500), queriesPerSize = 10)
        assertEquals(listOf(10, 50), result.sizes)
        assertEquals(listOf(250, 500, 1_000, 2_500, 5_000, 8_000), ScalingBenchmark.defaultSizes(8_000))
        assertArrayEquals(intArrayOf(100), ScalingBenchmark.defaultSizes(100).toIntArray())
    }

    @Test
    fun `quickSort mergeSort and insertionSort produce identical results`() {
        val movies = TestMovies.sample()
        SortCriterion.entries.forEach { criterion ->
            val quick = MovieSorter.sort(movies, SortAlgorithm.QUICK_SORT, criterion).sortedMovies.map { it.id }
            val merge = MovieSorter.sort(movies, SortAlgorithm.MERGE_SORT, criterion).sortedMovies.map { it.id }
            val insertion = MovieSorter.sort(movies, SortAlgorithm.INSERTION_SORT, criterion).sortedMovies.map { it.id }
            assertEquals("Mismatch on $criterion (merge)", quick, merge)
            assertEquals("Mismatch on $criterion (insertion)", quick, insertion)
        }
    }

    @Test
    fun `movie queue is FIFO and movie stack is LIFO`() {
        val (m1, m2, m3) = TestMovies.sample()

        val queue = MovieQueue<Movie>()
        queue.enqueue(m1)
        queue.enqueue(m2)
        queue.enqueue(m3)
        assertEquals(m1, queue.peek())
        assertEquals(m1, queue.dequeue())
        assertEquals(m2, queue.dequeue())
        assertEquals(1, queue.size)
        assertFalse(queue.isEmpty())

        val stack = MovieStack<Movie>()
        stack.push(m1)
        stack.push(m2)
        stack.push(m3)
        assertEquals(m3, stack.peek())
        assertEquals(m3, stack.pop())
        assertEquals(m2, stack.pop())
        assertEquals(1, stack.size)
    }
}
