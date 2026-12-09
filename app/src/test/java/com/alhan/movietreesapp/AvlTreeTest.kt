package com.alhan.movietreesapp

import com.alhan.movietreesapp.TestMovies.movie
import com.alhan.movietreesapp.features.movies.domain.tree.AvlTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ln

class AvlTreeTest {

    private fun log2(x: Double) = ln(x) / ln(2.0)

    /** Cota teórica de altura AVL: h < 1.4405·log₂(N + 2) − 0.3277. */
    private fun avlBound(n: Int) = 1.4405 * log2(n + 2.0) - 0.3277

    @Test
    fun `sequential inserts stay balanced (worst case for a plain BST)`() {
        val tree = AvlTree()
        TestMovies.sequential(10_000).forEach { tree.insert(it) }
        assertTrue(tree.isValid())
        assertEquals(10_000, tree.nodeCount)
        assertTrue("h=${tree.height()}", tree.height() <= avlBound(10_000))
        assertTrue(tree.rotationCount > 0)
    }

    @Test
    fun `2^k - 1 sequential keys build a perfect tree`() {
        val tree = AvlTree()
        TestMovies.sequential(127).forEach { tree.insert(it) }
        assertEquals(7, tree.height())
    }

    @Test
    fun `each rotation case keeps order and balance`() {
        // LL, RR, LR, RL con tres llaves cada uno.
        listOf(
            listOf("C", "B", "A"),
            listOf("A", "B", "C"),
            listOf("C", "A", "B"),
            listOf("A", "C", "B")
        ).forEach { keys ->
            val tree = AvlTree()
            keys.forEachIndexed { i, k -> tree.insert(movie(i.toLong(), k)) }
            assertTrue("case $keys", tree.isValid())
            assertEquals("case $keys", 2, tree.height())
            assertEquals(listOf("A", "B", "C"), tree.inOrderTraversal().map { it.title })
        }
    }

    @Test
    fun `search counts at most height steps`() {
        val tree = AvlTree()
        val movies = TestMovies.sequential(1_000).shuffled(java.util.Random(3))
        tree.insertAll(movies)
        movies.forEach {
            val (found, steps) = tree.search(it.title)
            assertNotNull(found)
            assertTrue(steps <= tree.height())
        }
        assertNull(tree.search("no existe").first)
    }

    @Test
    fun `duplicate title replaces instead of duplicating`() {
        val tree = AvlTree()
        tree.insert(movie(1L, "Dune", popularity = 1.0))
        tree.insert(movie(2L, "  DUNE ", popularity = 2.0))
        assertEquals(1, tree.nodeCount)
        assertEquals(2L, tree.search("dune").first?.id)
    }

    @Test
    fun `deletes keep the tree valid`() {
        val tree = AvlTree()
        val movies = TestMovies.sequential(2_000)
        tree.insertAll(movies)
        val random = java.util.Random(11)
        val toDelete = movies.shuffled(random).take(1_500)
        toDelete.forEach { assertTrue(tree.delete(it.title)) }
        assertTrue(tree.isValid())
        assertEquals(500, tree.nodeCount)
        assertFalse(tree.delete(toDelete.first().title))
        assertTrue(tree.height() <= avlBound(500))

        val remaining = movies.toSet() - toDelete.toSet()
        assertEquals(remaining.map { it.titleKey }.sorted(), tree.inOrderTraversal().map { it.titleKey })
    }

    @Test
    fun `snapshot of balanced tree fills the first levels`() {
        val tree = AvlTree()
        tree.insertAll(TestMovies.sequential(1_000))
        val snap = tree.snapshot(4)
        assertEquals(15, snap.size)
        assertEquals(setOf(0, 1, 2, 3), snap.map { it.depth }.toSet())
    }
}
