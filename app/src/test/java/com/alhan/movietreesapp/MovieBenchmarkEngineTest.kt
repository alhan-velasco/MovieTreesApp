package com.alhan.movietreesapp

import com.alhan.movietreesapp.features.movies.domain.engine.CustomHashTableEngine
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.engine.LinearListEngine
import com.alhan.movietreesapp.features.movies.domain.engine.MovieBenchmarkEngine
import com.alhan.movietreesapp.features.movies.domain.engine.NativeHashMapEngine
import com.alhan.movietreesapp.features.movies.domain.engine.TreeEngine
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.domain.model.TreeMode
import com.alhan.movietreesapp.features.movies.domain.sort.MovieSorter
import com.alhan.movietreesapp.features.movies.domain.structures.CustomHashTable
import com.alhan.movietreesapp.features.movies.domain.structures.MovieQueue
import com.alhan.movietreesapp.features.movies.domain.structures.MovieStack
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MovieBenchmarkEngineTest {

    private fun sampleMovies(): List<Movie> = listOf(
        Movie(1L, "Inception", 80.0, 8.8, 1000, "2010-07-16"),
        Movie(2L, "Avatar", 90.0, 7.6, 2000, "2009-12-18"),
        Movie(3L, "Matrix", 75.0, 8.7, 1500, "1999-03-31"),
        Movie(4L, "Interstellar", 85.0, 8.6, 1800, "2014-11-07"),
        Movie(5L, "Dune", 88.0, 8.1, 1200, "2021-10-22"),
        Movie(6L, "Zoolander", 50.0, 6.5, 500, "2001-09-28")
    )

    private fun createEngine(): MovieBenchmarkEngine = MovieBenchmarkEngine(
        listOf(
            CustomHashTableEngine(),
            NativeHashMapEngine(),
            TreeEngine(TreeMode.ORDERED),
            LinearListEngine(),
            TreeEngine(TreeMode.STACK),
            TreeEngine(TreeMode.QUEUE)
        )
    )

    @Test
    fun `buildAll and searchAll find the same movie across all 6 engines`() = runBlocking {
        val engine = createEngine()
        val movies = sampleMovies()

        val builds = engine.buildAll(movies)
        assertEquals(6, builds.size)

        val results = engine.searchAll("  zoolander ")
        assertEquals(6, results.size)
        results.forEach { metric ->
            assertNotNull("Expected ${metric.engineId} to find Zoolander", metric.foundMovie)
            assertEquals(6L, metric.foundMovie?.id)
            assertTrue(metric.steps > 0)
        }
    }

    @Test
    fun `insertAll and deleteAll synchronize all six engines`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(sampleMovies())

        val newMovie = Movie(99L, "Blade Runner", 70.0, 8.2, 900, "1982-06-25")
        val insertMetrics = engine.insertAll(newMovie)
        assertEquals(6, insertMetrics.size)

        val afterInsert = engine.searchAll("Blade Runner")
        assertTrue(afterInsert.all { it.foundMovie?.id == 99L })

        val deleted = engine.deleteAll("Blade Runner")
        assertTrue(deleted)

        val afterDelete = engine.searchAll("Blade Runner")
        assertTrue(afterDelete.all { it.foundMovie == null })
    }

    @Test
    fun `hash and bst use fewer steps than linear scan and batch computes bounds`() = runBlocking {
        val movies = (1..300).map { i ->
            Movie(i.toLong(), "Movie ${i.toString().padStart(3, '0')}", i.toDouble(), 7.0, 10, "2020-01-01")
        }.shuffled(java.util.Random(42))

        val engine = createEngine()
        engine.buildAll(movies)

        val results = engine.searchAll("Movie 299").associateBy { it.engineId }
        val hashSteps = results.getValue(EngineId.CUSTOM_HASH).steps
        val bstSteps = results.getValue(EngineId.BST_ORDERED).steps
        val listSteps = results.getValue(EngineId.RAW_LIST).steps

        assertNotNull(results.getValue(EngineId.CUSTOM_HASH).foundMovie)
        assertNotNull(results.getValue(EngineId.BST_ORDERED).foundMovie)
        assertNull(engine.searchAll("NonExistentMovie").first().foundMovie)
        assertTrue("Expected Hash ($hashSteps) <= BST ($bstSteps)", hashSteps <= bstSteps)
        assertTrue("Expected BST ($bstSteps) < Linear ($listSteps)", bstSteps < listSteps)

        val batch = engine.runBatchBenchmark(movies.take(50).map { it.title })
        assertEquals(6, batch.size)
        batch.forEach { summary ->
            assertTrue(summary.minSteps <= summary.avgSteps)
            assertTrue(summary.avgSteps <= summary.maxSteps)
        }
    }

    @Test
    fun `custom hash table triggers rehashing at load factor 0_75 and tracks telemetry`() {
        val table = CustomHashTable(initialCapacity = 16, maxLoadFactor = 0.75)
        var observedRehash = false
        for (i in 1..40) {
            val outcome = table.put(Movie(i.toLong(), "Film $i", 10.0, 7.0, 5, "2024-01-01"))
            if (outcome.rehashed) observedRehash = true
        }
        val telemetry = table.telemetry()
        assertTrue(observedRehash)
        assertTrue(telemetry.rehashCount >= 2)
        assertTrue(telemetry.capacity > 16)
        assertTrue(telemetry.loadFactor <= 0.75)
        assertEquals(40, telemetry.size)
    }

    @Test
    fun `bst inOrderTraversal returns alphabetical order without sorting`() = runBlocking {
        val engine = createEngine()
        engine.buildAll(sampleMovies())
        val (inOrder, _) = engine.inOrderCatalog()
        assertEquals(
            listOf("Avatar", "Dune", "Inception", "Interstellar", "Matrix", "Zoolander"),
            inOrder.map { it.title }
        )
    }

    @Test
    fun `quickSort mergeSort and insertionSort produce identical results`() {
        val movies = sampleMovies()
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
        val m1 = sampleMovies()[0]
        val m2 = sampleMovies()[1]
        val m3 = sampleMovies()[2]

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
