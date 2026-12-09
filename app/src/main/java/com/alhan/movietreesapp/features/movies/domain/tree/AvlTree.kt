package com.alhan.movietreesapp.features.movies.domain.tree

import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * Árbol AVL ordenado por título normalizado.
 *
 * Tras cada inserción o borrado se recalculan alturas en el camino de vuelta y se aplican
 * rotaciones simples (LL / RR) o dobles (LR / RL) cuando el factor de balance sale de
 * [-1, 1]. Eso garantiza h ≤ ~1.44·log₂(N + 2), así que la recursión es segura
 * (≈ 20 niveles con 10k películas) y la búsqueda es O(log N) en el peor caso, sin
 * importar el orden en que lleguen los títulos.
 *
 * Semántica de conjunto: insertar un título que ya existe reemplaza la película
 * (igual que las tablas hash), no crea un duplicado.
 */
class AvlTree : TreeInspectable {

    private class Node(var movie: Movie) {
        var left: Node? = null
        var right: Node? = null
        var height: Int = 1
    }

    private var root: Node? = null

    var nodeCount: Int = 0
        private set

    /** Total de rotaciones aplicadas desde el último [clear] (una doble cuenta como 2). */
    var rotationCount: Int = 0
        private set

    // Contadores de la operación en curso.
    private var opSteps = 0

    /** Inserta y devuelve el número de comparaciones de llave realizadas. */
    fun insert(movie: Movie): Int {
        opSteps = 0
        root = insertRec(root, movie)
        return opSteps.coerceAtLeast(1)
    }

    fun insertAll(movies: List<Movie>) {
        for (movie in movies) insert(movie)
    }

    private fun insertRec(node: Node?, movie: Movie): Node {
        if (node == null) {
            nodeCount++
            return Node(movie)
        }
        opSteps++
        val c = movie.titleKey.compareTo(node.movie.titleKey)
        when {
            c < 0 -> node.left = insertRec(node.left, movie)
            c > 0 -> node.right = insertRec(node.right, movie)
            else -> {
                node.movie = movie
                return node
            }
        }
        return rebalance(node)
    }

    fun search(title: String): Pair<Movie?, Int> {
        val key = Movie.normalize(title)
        var steps = 0
        var current = root
        while (current != null) {
            steps++
            val c = key.compareTo(current.movie.titleKey)
            if (c == 0) return Pair(current.movie, steps)
            current = if (c < 0) current.left else current.right
        }
        return Pair(null, steps)
    }

    fun delete(title: String): Boolean {
        val before = nodeCount
        root = deleteRec(root, Movie.normalize(title))
        return nodeCount < before
    }

    private fun deleteRec(node: Node?, key: String): Node? {
        if (node == null) return null
        val c = key.compareTo(node.movie.titleKey)
        when {
            c < 0 -> node.left = deleteRec(node.left, key)
            c > 0 -> node.right = deleteRec(node.right, key)
            else -> {
                val left = node.left
                val right = node.right
                if (left == null || right == null) {
                    nodeCount--
                    return left ?: right
                }
                // Dos hijos: copiar el sucesor y borrarlo del subárbol derecho.
                var successor: Node = right
                while (successor.left != null) successor = successor.left!!
                node.movie = successor.movie
                node.right = deleteRec(right, successor.movie.titleKey)
            }
        }
        return rebalance(node)
    }

    private fun h(node: Node?): Int = node?.height ?: 0

    private fun update(node: Node) {
        node.height = 1 + maxOf(h(node.left), h(node.right))
    }

    private fun balanceFactor(node: Node): Int = h(node.left) - h(node.right)

    private fun rebalance(node: Node): Node {
        update(node)
        val balance = balanceFactor(node)
        return when {
            balance > 1 -> {
                // Caso LR: primero rotar el hijo izquierdo a la izquierda.
                if (balanceFactor(node.left!!) < 0) node.left = rotateLeft(node.left!!)
                rotateRight(node)
            }
            balance < -1 -> {
                // Caso RL: primero rotar el hijo derecho a la derecha.
                if (balanceFactor(node.right!!) > 0) node.right = rotateRight(node.right!!)
                rotateLeft(node)
            }
            else -> node
        }
    }

    private fun rotateRight(y: Node): Node {
        val x = y.left!!
        y.left = x.right
        x.right = y
        update(y)
        update(x)
        rotationCount++
        return x
    }

    private fun rotateLeft(x: Node): Node {
        val y = x.right!!
        x.right = y.left
        y.left = x
        update(x)
        update(y)
        rotationCount++
        return y
    }

    override fun height(): Int = h(root)

    override fun snapshot(maxDepth: Int): List<TreeSnapshotNode> =
        snapshotLevels(root, maxDepth, { it.left }, { it.right }, { it.movie.title })

    fun inOrderTraversal(): List<Movie> {
        val result = ArrayList<Movie>(nodeCount)
        val stack = ArrayDeque<Node>()
        var current = root
        while (current != null || stack.isNotEmpty()) {
            while (current != null) {
                stack.addLast(current)
                current = current.left
            }
            val node = stack.removeLast()
            result.add(node.movie)
            current = node.right
        }
        return result
    }

    /** Verifica la invariante AVL y el orden BST en todo el árbol (para tests). */
    fun isValid(): Boolean {
        fun check(node: Node?, low: String?, high: String?): Int {
            if (node == null) return 0
            val key = node.movie.titleKey
            if (low != null && key <= low) return -1
            if (high != null && key >= high) return -1
            val lh = check(node.left, low, key)
            val rh = check(node.right, key, high)
            if (lh < 0 || rh < 0) return -1
            if (kotlin.math.abs(lh - rh) > 1) return -1
            val computed = 1 + maxOf(lh, rh)
            return if (computed == node.height) computed else -1
        }
        return check(root, null, null) >= 0
    }

    fun clear() {
        root = null
        nodeCount = 0
        rotationCount = 0
    }
}
