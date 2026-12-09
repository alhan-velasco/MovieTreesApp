package com.alhan.movietreesapp

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.domain.sort.MovieSorter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MovieSorterTest {

    /** Datos con muchos empates en popularidad/rating/fecha, pero títulos e ids únicos. */
    private fun randomMovies(n: Int, seed: Int): List<Movie> {
        val r = Random(seed)
        return (1..n).map { i ->
            Movie(
                id = i.toLong(),
                title = "T${r.nextInt(1_000_000)}-$i",
                popularity = r.nextInt(20).toDouble(),
                voteAverage = r.nextInt(10).toDouble(),
                voteCount = r.nextInt(5),
                releaseDate = "20${r.nextInt(10, 25)}-0${r.nextInt(1, 10)}-01"
            )
        }
    }

    @Test
    fun `all algorithms agree and are sorted for every criterion`() {
        listOf(0, 1, 2, 11, 500).forEach { n ->
            val movies = randomMovies(n, seed = n)
            SortCriterion.entries.forEach { criterion ->
                val results = SortAlgorithm.entries.map { MovieSorter.sort(movies, it, criterion) }
                val reference = movies.sortedWith(comparatorFor(criterion))
                results.forEach { r ->
                    assertEquals(
                        "${r.algorithm} n=$n $criterion",
                        reference.map { it.id },
                        r.sortedMovies.map { it.id }
                    )
                }
            }
        }
    }

    @Test
    fun `sort does not mutate the input and counts comparisons`() {
        val movies = randomMovies(300, seed = 9)
        val copy = movies.toList()
        val quick = MovieSorter.sort(movies, SortAlgorithm.QUICK_SORT, SortCriterion.TITLE)
        val insertion = MovieSorter.sort(movies, SortAlgorithm.INSERTION_SORT, SortCriterion.TITLE)
        assertEquals(copy, movies)
        assertTrue(quick.comparisons > 0)
        // O(N log N) vs O(N²) en datos aleatorios.
        assertTrue(insertion.comparisons > quick.comparisons * 3)
    }

    @Test
    fun `already sorted input is the best case for insertion sort`() {
        val sorted = randomMovies(1_000, seed = 4).sortedBy { it.titleKey }
        val result = MovieSorter.sort(sorted, SortAlgorithm.INSERTION_SORT, SortCriterion.TITLE)
        assertEquals(999L, result.comparisons)
    }

    // Debe coincidir con MovieSorter: criterios con desempate total.
    private fun comparatorFor(c: SortCriterion): Comparator<Movie> = when (c) {
        SortCriterion.POPULARITY -> compareByDescending<Movie> { it.popularity }.thenBy { it.titleKey }.thenBy { it.id }
        SortCriterion.RATING -> compareByDescending<Movie> { it.voteAverage }.thenByDescending { it.voteCount }.thenBy { it.id }
        SortCriterion.YEAR -> compareByDescending<Movie> { it.releaseDate }.thenByDescending { it.popularity }.thenBy { it.id }
        SortCriterion.TITLE -> compareBy<Movie> { it.titleKey }.thenBy { it.id }
    }
}
