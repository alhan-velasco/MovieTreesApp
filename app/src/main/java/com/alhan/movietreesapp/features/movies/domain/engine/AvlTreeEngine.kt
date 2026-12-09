package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.tree.AvlTree
import com.alhan.movietreesapp.features.movies.domain.tree.TreeInspectable
import com.alhan.movietreesapp.features.movies.domain.tree.TreeSnapshotNode
import java.util.Locale
import kotlin.math.ln

/**
 * Strategy adapter around [AvlTree]: el contrapunto del BST sin balancear. Con los mismos
 * datos y el mismo orden de llegada, su altura se mantiene cerca de log₂(N).
 */
class AvlTreeEngine : SearchEngineStrategy, TreeInspectable {
    override val id: EngineId = EngineId.AVL_BALANCED
    override val displayName: String = "Árbol AVL Balanceado"
    override val searchBigO: String = "O(log N) garantizado"
    override val insertBigO: String = "O(log N) + rotaciones"

    private var tree = AvlTree()

    override fun build(movies: List<Movie>) {
        tree = AvlTree()
        tree.insertAll(movies)
    }

    override fun search(title: String): Pair<Movie?, Int> = tree.search(title)

    override fun insert(movie: Movie): Int = tree.insert(movie)

    override fun delete(title: String): Boolean = tree.delete(title)

    override fun height(): Int = tree.height()

    override fun snapshot(maxDepth: Int): List<TreeSnapshotNode> = tree.snapshot(maxDepth)

    fun inOrderMovies(): List<Movie> = tree.inOrderTraversal()

    override fun stats(): EngineStats {
        val n = tree.nodeCount
        val h = tree.height()
        val log2N = if (n > 0) ln(n.toDouble()) / ln(2.0) else 0.0
        return EngineStats(
            engineId = id,
            displayName = displayName,
            itemCount = n,
            height = h,
            theoreticalLog2N = log2N,
            summary = "Altura: $h · log₂(N): ${String.format(Locale.US, "%.1f", log2N)} · ${tree.rotationCount} rotaciones"
        )
    }

    override fun clear() {
        tree.clear()
    }
}
