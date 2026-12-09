package com.alhan.movietreesapp

import com.alhan.movietreesapp.TestMovies.movie
import com.alhan.movietreesapp.features.movies.domain.model.TreeMode
import com.alhan.movietreesapp.features.movies.domain.tree.MovieTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MovieTreeTest {

    /**
     * BST con forma conocida:
     *            M
     *          /   \
     *         F     T
     *        / \   / \
     *       C   H R   W
     *            \
     *             J
     */
    private fun shapedBst(): MovieTree = MovieTree(TreeMode.ORDERED).apply {
        listOf("M", "F", "T", "C", "H", "R", "W", "J").forEachIndexed { i, t -> insert(movie(i.toLong(), t)) }
    }

    private fun MovieTree.titles() = inOrderTraversal().map { it.title }

    @Test
    fun `in-order traversal of ordered tree is sorted`() {
        val tree = MovieTree(TreeMode.ORDERED)
        TestMovies.sequential(200).shuffled(java.util.Random(7)).forEach { tree.insert(it) }
        val keys = tree.inOrderTraversal().map { it.titleKey }
        assertEquals(keys.sorted(), keys)
        assertEquals(200, tree.nodeCount)
    }

    @Test
    fun `delete leaf`() {
        val tree = shapedBst()
        assertTrue(tree.deleteByTitle("C"))
        assertEquals(listOf("F", "H", "J", "M", "R", "T", "W"), tree.titles())
        assertEquals(7, tree.nodeCount)
    }

    @Test
    fun `delete node with one child`() {
        val tree = shapedBst()
        assertTrue(tree.deleteByTitle("H")) // J sube a su lugar
        assertEquals(listOf("C", "F", "J", "M", "R", "T", "W"), tree.titles())
        assertEquals("J", tree.root!!.left!!.right!!.movie.title)
    }

    @Test
    fun `delete node with two children uses in-order successor`() {
        val tree = shapedBst()
        assertTrue(tree.deleteByTitle("F")) // sucesor H (tiene hijo derecho J)
        assertEquals(listOf("C", "H", "J", "M", "R", "T", "W"), tree.titles())
        assertEquals("H", tree.root!!.left!!.movie.title)
        assertEquals("J", tree.root!!.left!!.right!!.movie.title)
    }

    @Test
    fun `delete root with two children whose successor is the right child`() {
        val tree = MovieTree(TreeMode.ORDERED).apply {
            listOf("B", "A", "C", "D").forEachIndexed { i, t -> insert(movie(i.toLong(), t)) }
        }
        assertTrue(tree.deleteByTitle("B"))
        assertEquals("C", tree.root!!.movie.title)
        assertEquals(listOf("A", "C", "D"), tree.titles())
    }

    @Test
    fun `delete root repeatedly empties the tree`() {
        val tree = shapedBst()
        while (tree.root != null) assertTrue(tree.deleteByTitle(tree.root!!.movie.title))
        assertEquals(0, tree.nodeCount)
        assertFalse(tree.deleteByTitle("M"))
    }

    @Test
    fun `degenerate bst with sorted titles does not overflow the stack`() {
        val tree = MovieTree(TreeMode.ORDERED)
        val movies = TestMovies.sequential(9_999)
        tree.insertAll(movies)
        assertEquals(9_999, tree.height())

        // Borrar el último y uno intermedio recorre toda la cadena: antes era recursivo.
        assertTrue(tree.deleteByTitle(movies.last().title))
        assertTrue(tree.deleteByTitle(movies[5_000].title))
        assertEquals(9_997, tree.nodeCount)
        assertNull(tree.searchByTitle(movies.last().title).first)
        assertEquals(9_997, tree.inOrderTraversal().size)
    }

    @Test
    fun `stack mode inserts at the root and searches the whole chain`() {
        val tree = MovieTree(TreeMode.STACK)
        val movies = TestMovies.sequential(50)
        movies.forEach { assertEquals(1, tree.insert(it)) }
        assertEquals(50, tree.height())
        assertEquals(movies.last().title, tree.root!!.movie.title)
        val (found, steps) = tree.searchByTitle(movies.first().title)
        assertNotNull(found)
        assertEquals(50, steps)
    }

    @Test
    fun `queue mode bulk insert equals one by one insert`() {
        val movies = TestMovies.sequential(100)
        val bulk = MovieTree(TreeMode.QUEUE).apply { insertAll(movies) }
        val single = MovieTree(TreeMode.QUEUE).apply { movies.forEach { insert(it) } }
        assertEquals(single.inOrderTraversal(), bulk.inOrderTraversal())
        assertEquals(100, bulk.height())
        assertEquals(100, bulk.insert(movie(999L, "Tail"))) // 1 + 99 saltos por la espina
    }

    @Test
    fun `unordered delete keeps remaining nodes reachable`() {
        listOf(TreeMode.STACK, TreeMode.QUEUE).forEach { mode ->
            val tree = MovieTree(mode)
            val movies = TestMovies.sequential(30)
            tree.insertAll(movies)
            assertTrue(tree.deleteByTitle(movies[15].title))
            assertFalse(tree.deleteByTitle(movies[15].title))
            assertEquals(29, tree.nodeCount)
            movies.filterIndexed { i, _ -> i != 15 }.forEach {
                assertNotNull("$mode lost ${it.title}", tree.searchByTitle(it.title).first)
            }
        }
    }

    @Test
    fun `snapshot positions follow complete-tree indexing`() {
        val snap = shapedBst().snapshot(4).associateBy { it.title }
        assertEquals(0 to 0, snap.getValue("M").depth to snap.getValue("M").position)
        assertEquals(1 to 0, snap.getValue("F").depth to snap.getValue("F").position)
        assertEquals(2 to 3, snap.getValue("W").depth to snap.getValue("W").position)
        assertEquals(3 to 3, snap.getValue("J").depth to snap.getValue("J").position)
        assertEquals(3, shapedBst().snapshot(3).maxOf { it.depth } + 1)
    }
}
