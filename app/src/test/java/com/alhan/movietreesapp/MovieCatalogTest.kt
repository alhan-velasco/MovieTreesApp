package com.alhan.movietreesapp

import com.alhan.movietreesapp.TestMovies.movie
import com.alhan.movietreesapp.features.movies.domain.catalog.MovieCatalog
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MovieCatalogTest {

    @Test
    fun `deduplicate keeps most popular per normalized title in first-seen order`() {
        val raw = listOf(
            movie(1L, "Dune", popularity = 10.0),
            movie(2L, "Avatar", popularity = 50.0),
            movie(3L, " DUNE ", popularity = 90.0),
            movie(4L, "Dune", popularity = 20.0),
            movie(2L, "Avatar", popularity = 50.0)
        )
        val result = MovieCatalog.deduplicateByTitle(raw)
        assertEquals(listOf(3L, 2L), result.map { it.id })
        assertEquals(result.size, result.map { it.titleKey }.distinct().size)
    }

    @Test
    fun `lookups by id and title and removal`() {
        val catalog = MovieCatalog()
        catalog.replaceAll(TestMovies.sample())
        assertEquals(6L, catalog.maxId)
        assertEquals(7L, catalog.nextId())
        assertTrue(catalog.containsTitle("  matrix"))
        assertEquals("Dune", catalog.findById(5L)?.title)

        assertEquals("Matrix", catalog.removeByTitle("MATRIX")?.title)
        assertFalse(catalog.containsTitle("Matrix"))
        assertNull(catalog.findById(3L))
        assertNull(catalog.removeByTitle("Matrix"))
        assertEquals(5, catalog.size)
    }

    @Test
    fun `filters and rankings`() {
        val catalog = MovieCatalog()
        catalog.replaceAll(
            listOf(
                Movie(1L, "A", 10.0, 7.0, 1, "2020-01-01", genreIds = listOf(28)),
                Movie(2L, "B", 30.0, 7.0, 1, "2021-01-01", genreIds = listOf(28, 18)),
                Movie(3L, "C", 20.0, 7.0, 1, "2020-05-01", genreIds = listOf(18))
            )
        )
        assertEquals(listOf("B", "A"), catalog.byGenre("action").map { it.title })
        assertEquals(listOf("C", "A"), catalog.byYear(2020).map { it.title })
        assertEquals(listOf("B", "C"), catalog.topBy(2) { it.popularity }.map { it.title })
        assertEquals(listOf("Action", "Drama"), catalog.genresPresent())
        assertEquals(listOf(2021, 2020), catalog.recentYears(5))
        assertEquals(10, catalog.randomTitles(10, kotlin.random.Random(1)).size)
        assertTrue(MovieCatalog().randomTitles(10, kotlin.random.Random(1)).isEmpty())
    }
}
