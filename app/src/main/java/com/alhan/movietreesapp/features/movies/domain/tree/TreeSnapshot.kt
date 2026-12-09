package com.alhan.movietreesapp.features.movies.domain.tree

/**
 * Nodo de una "foto" de los primeros niveles de un árbol, para dibujarlo en pantalla.
 * [position] es el índice del nodo dentro de su nivel si el árbol estuviera completo
 * (0 .. 2^depth - 1); así el hijo izquierdo de p es 2p y el derecho 2p + 1.
 */
data class TreeSnapshotNode(
    val title: String,
    val depth: Int,
    val position: Int
)

/** Motores que pueden exponer la forma de su árbol. */
interface TreeInspectable {
    fun height(): Int
    fun snapshot(maxDepth: Int): List<TreeSnapshotNode>
}

/**
 * Recorre en anchura los primeros [maxDepth] niveles. Genérico para servir tanto a
 * [MovieTree] como a [AvlTree] sin exponer sus nodos internos.
 */
internal inline fun <N : Any> snapshotLevels(
    root: N?,
    maxDepth: Int,
    crossinline left: (N) -> N?,
    crossinline right: (N) -> N?,
    crossinline title: (N) -> String
): List<TreeSnapshotNode> {
    if (root == null || maxDepth <= 0) return emptyList()
    val result = ArrayList<TreeSnapshotNode>()
    val queue = ArrayDeque<Triple<N, Int, Int>>()
    queue.addLast(Triple(root, 0, 0))
    while (queue.isNotEmpty()) {
        val (node, depth, position) = queue.removeFirst()
        result.add(TreeSnapshotNode(title(node), depth, position))
        if (depth + 1 < maxDepth) {
            left(node)?.let { queue.addLast(Triple(it, depth + 1, position * 2)) }
            right(node)?.let { queue.addLast(Triple(it, depth + 1, position * 2 + 1)) }
        }
    }
    return result
}
