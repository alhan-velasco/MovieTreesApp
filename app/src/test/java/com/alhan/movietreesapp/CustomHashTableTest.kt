package com.alhan.movietreesapp

import com.alhan.movietreesapp.TestMovies.movie
import com.alhan.movietreesapp.features.movies.domain.structures.CustomHashTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomHashTableTest {

    @Test
    fun `rehash triggers past load factor 0_75 and keeps every key`() {
        val table = CustomHashTable(initialCapacity = 16, maxLoadFactor = 0.75)
        val rehashes = (1..40).count { i -> table.put(movie(i.toLong(), "Film $i")).rehashed }
        val t = table.telemetry()
        assertEquals(t.rehashCount, rehashes)
        assertTrue(t.rehashCount >= 2)
        assertEquals(64, t.capacity)
        assertTrue(t.loadFactor <= 0.75)
        assertEquals(40, t.size)
        (1..40).forEach { assertNotNull(table.get("film $it").first) }
    }

    @Test
    fun `rehash cost equals the number of relocated nodes`() {
        val table = CustomHashTable(initialCapacity = 16)
        repeat(12) { table.put(movie(it.toLong(), "K$it")) }
        val result = table.put(movie(99L, "K99"))
        assertEquals(12, result.rehashSteps)
        assertEquals(12, table.lastInsertRehashSteps)
        val next = table.put(movie(100L, "K100"))
        assertFalse(next.rehashed)
        assertEquals(0, table.lastInsertRehashSteps)
    }

    @Test
    fun `put with existing key replaces without growing`() {
        val table = CustomHashTable()
        table.put(movie(1L, "Dune"))
        table.put(movie(2L, " dune "))
        assertEquals(1, table.size)
        assertEquals(2L, table.get("DUNE").first?.id)
    }

    @Test
    fun `collisions chain and remove works at head, middle and tail`() {
        // Capacidad 8 sin rehash (α máx alto) para forzar cadenas largas.
        val table = CustomHashTable(initialCapacity = 8, maxLoadFactor = 100.0)
        val titles = (1..40).map { "T$it" }
        titles.forEachIndexed { i, t -> table.put(movie(i.toLong(), t)) }
        val t = table.telemetry()
        assertEquals(8, t.capacity)
        assertTrue(t.totalCollisions >= 32)
        assertTrue(t.longestBucket >= 5)

        // Algún título con búsqueda de varios pasos (no está en la cabeza de su cadena).
        assertTrue(titles.any { table.get(it).second > 1 })

        titles.filterIndexed { i, _ -> i % 3 == 0 }.forEach { assertTrue(table.remove(it)) }
        titles.forEachIndexed { i, title ->
            if (i % 3 == 0) assertNull(table.get(title).first) else assertNotNull(table.get(title).first)
        }
        assertFalse(table.remove("T1"))
        assertEquals(40 - 14, table.size)
    }

    @Test
    fun `miss on empty bucket costs one probe`() {
        val table = CustomHashTable()
        assertEquals(Pair(null, 1), table.get("nada"))
    }

    @Test
    fun `clear resets telemetry`() {
        val table = CustomHashTable()
        repeat(50) { table.put(movie(it.toLong(), "X$it")) }
        table.clear()
        val t = table.telemetry()
        assertEquals(0, t.size)
        assertEquals(0, t.rehashCount)
        assertEquals(CustomHashTable.DEFAULT_INITIAL_CAPACITY, t.capacity)
    }
}
