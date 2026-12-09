package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.TreeMode
import com.alhan.movietreesapp.features.movies.domain.tree.MovieTree
import com.alhan.movietreesapp.features.movies.domain.tree.TreeInspectable
import com.alhan.movietreesapp.features.movies.domain.tree.TreeSnapshotNode
import java.util.Locale
import kotlin.math.ln

/**
 * Strategy adapter around [MovieTree] supporting BST Ordered, Stack (LIFO), and Queue (FIFO) modes.
 */
class TreeEngine(private val mode: TreeMode) : SearchEngineStrategy, TreeInspectable {

    override val id: EngineId = when (mode) {
        TreeMode.ORDERED -> EngineId.BST_ORDERED
        TreeMode.STACK -> EngineId.TREE_STACK
        TreeMode.QUEUE -> EngineId.TREE_QUEUE
    }

    override val displayName: String = when (mode) {
        TreeMode.ORDERED -> "Árbol BST Ordenado"
        TreeMode.STACK -> "Árbol Pila (LIFO)"
        TreeMode.QUEUE -> "Árbol Cola (FIFO)"
    }

    override val searchBigO: String = when (mode) {
        TreeMode.ORDERED -> "O(log N) prom. · O(N) peor"
        TreeMode.STACK, TreeMode.QUEUE -> "O(N) degenerado"
    }

    override val insertBigO: String = when (mode) {
        TreeMode.ORDERED -> "O(log N) prom. · O(N) peor"
        TreeMode.STACK -> "O(1) en raíz"
        TreeMode.QUEUE -> "O(N) al final"
    }

    private var tree: MovieTree = MovieTree(mode)

    override fun build(movies: List<Movie>) {
        tree = MovieTree(mode)
        tree.insertAll(movies)
    }

    override fun search(title: String): Pair<Movie?, Int> = tree.searchByTitle(title)

    override fun insert(movie: Movie): Int = tree.insert(movie)

    override fun delete(title: String): Boolean = tree.deleteByTitle(title)

    fun inOrderMovies(): List<Movie> = tree.inOrderTraversal()

    override fun height(): Int = tree.height()

    override fun snapshot(maxDepth: Int): List<TreeSnapshotNode> = tree.snapshot(maxDepth)

    override fun stats(): EngineStats {
        val n = tree.nodeCount
        val h = tree.height()
        val log2N = if (n > 0) ln(n.toDouble()) / ln(2.0) else 0.0
        val summary = if (mode == TreeMode.ORDERED) {
            "Altura: $h · log₂(N): ${String.format(Locale.US, "%.1f", log2N)}"
        } else {
            "Altura: $h (degenerado lineal)"
        }
        return EngineStats(
            engineId = id,
            displayName = displayName,
            itemCount = n,
            height = h,
            theoreticalLog2N = log2N,
            summary = summary
        )
    }

    override fun clear() {
        tree.clear()
    }
}
