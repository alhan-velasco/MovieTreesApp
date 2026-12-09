package com.alhan.movietreesapp.features.movies.domain.tree

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.TreeMode

/**
 * Árbol binario con tres formas de inserción (ver [TreeMode]).
 *
 * Todas las operaciones son iterativas: en modo STACK/QUEUE, o en un BST sin balancear
 * alimentado con títulos ya ordenados, la altura llega a N y una versión recursiva
 * provocaría StackOverflowError.
 */
class MovieTree(val mode: TreeMode) : TreeInspectable {
    var root: MovieNode? = null
        private set

    var nodeCount: Int = 0
        private set

    fun insert(movie: Movie): Int = when (mode) {
        TreeMode.ORDERED -> insertOrdered(movie)
        TreeMode.STACK -> insertStackMode(movie)
        TreeMode.QUEUE -> insertQueueMode(movie)
    }

    /**
     * Carga masiva inicial. En modo QUEUE (FIFO) se guarda una referencia local a la cola
     * de la espina derecha, de modo que construir N nodos cuesta O(N) en lugar de O(N²)
     * (~50 millones de saltos con 10k películas, lo que bloqueaba el arranque en el teléfono).
     * La estructura resultante es idéntica a llamar [insert] N veces.
     * Las inserciones interactivas posteriores siguen recorriendo la espina: O(N) real.
     */
    fun insertAll(movies: List<Movie>) {
        if (mode != TreeMode.QUEUE) {
            for (movie in movies) insert(movie)
            return
        }
        var tail = root
        while (tail?.right != null) tail = tail.right
        for (movie in movies) {
            val newNode = MovieNode(movie)
            if (tail == null) root = newNode else tail.right = newNode
            tail = newNode
            nodeCount++
        }
    }

    private fun insertOrdered(movie: Movie): Int {
        val newNode = MovieNode(movie)
        var current = root
        if (current == null) {
            root = newNode
            nodeCount++
            return 1
        }
        var steps = 0
        while (true) {
            steps++
            val c = movie.titleKey.compareTo(current!!.movie.titleKey)
            if (c < 0) {
                if (current.left == null) { current.left = newNode; break }
                current = current.left
            } else {
                if (current.right == null) { current.right = newNode; break }
                current = current.right
            }
        }
        nodeCount++
        return steps
    }

    private fun insertStackMode(movie: Movie): Int {
        val newNode = MovieNode(movie)
        newNode.left = root
        root = newNode
        nodeCount++
        return 1
    }

    private fun insertQueueMode(movie: Movie): Int {
        val newNode = MovieNode(movie)
        var steps = 1
        if (root == null) {
            root = newNode
        } else {
            var temp = root!!
            while (temp.right != null) {
                temp = temp.right!!
                steps++
            }
            temp.right = newNode
        }
        nodeCount++
        return steps
    }

    fun searchByTitle(title: String): Pair<Movie?, Int> {
        val key = Movie.normalize(title)
        return if (mode == TreeMode.ORDERED) searchOrdered(key) else searchFullTraversal(key)
    }

    private fun searchOrdered(key: String): Pair<Movie?, Int> {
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

    private fun searchFullTraversal(key: String): Pair<Movie?, Int> {
        var steps = 0
        val stack = ArrayDeque<MovieNode>()
        root?.let { stack.addLast(it) }
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            steps++
            if (node.movie.titleKey == key) return Pair(node.movie, steps)
            node.right?.let { stack.addLast(it) }
            node.left?.let { stack.addLast(it) }
        }
        return Pair(null, steps)
    }

    fun deleteByTitle(title: String): Boolean {
        val key = Movie.normalize(title)
        return if (mode == TreeMode.ORDERED) deleteOrdered(key) else deleteUnordered(key)
    }

    /**
     * Borrado BST iterativo. Casos:
     *  - 0 o 1 hijo: el hijo (o null) ocupa el lugar del nodo.
     *  - 2 hijos: el sucesor in-order (mínimo del subárbol derecho) se desengancha y
     *    se coloca en el lugar del nodo, heredando sus dos subárboles.
     */
    private fun deleteOrdered(key: String): Boolean {
        var parent: MovieNode? = null
        var target = root
        while (target != null) {
            val c = key.compareTo(target.movie.titleKey)
            if (c == 0) break
            parent = target
            target = if (c < 0) target.left else target.right
        }
        if (target == null) return false

        val left = target.left
        val right = target.right
        val replacement: MovieNode? = if (left != null && right != null) {
            var successorParent: MovieNode = target
            var successor: MovieNode = right
            while (successor.left != null) {
                successorParent = successor
                successor = successor.left!!
            }
            if (successorParent !== target) {
                // El sucesor no tiene hijo izquierdo: su hijo derecho sube a su lugar.
                successorParent.left = successor.right
                successor.right = right
            }
            successor.left = left
            successor
        } else {
            left ?: right
        }

        replaceChild(parent, target, replacement)
        nodeCount--
        return true
    }

    /** Borrado en árboles sin orden (STACK / QUEUE): búsqueda completa + reenganche. */
    private fun deleteUnordered(key: String): Boolean {
        var parent: MovieNode? = null
        var found: MovieNode? = null
        val stack = ArrayDeque<Pair<MovieNode, MovieNode?>>()
        root?.let { stack.addLast(Pair(it, null)) }
        while (stack.isNotEmpty()) {
            val (node, p) = stack.removeLast()
            if (node.movie.titleKey == key) { found = node; parent = p; break }
            node.right?.let { stack.addLast(Pair(it, node)) }
            node.left?.let { stack.addLast(Pair(it, node)) }
        }
        val node = found ?: return false

        val replacement: MovieNode? = when {
            node.left == null -> node.right
            node.right == null -> node.left
            else -> {
                var rightmost = node.left!!
                while (rightmost.right != null) rightmost = rightmost.right!!
                rightmost.right = node.right
                node.left
            }
        }
        replaceChild(parent, node, replacement)
        nodeCount--
        return true
    }

    private fun replaceChild(parent: MovieNode?, child: MovieNode, replacement: MovieNode?) {
        when {
            parent == null -> root = replacement
            parent.left === child -> parent.left = replacement
            else -> parent.right = replacement
        }
    }

    /** Altura por niveles (BFS), iterativa para soportar árboles degenerados. */
    override fun height(): Int {
        val start = root ?: return 0
        var levels = 0
        val queue = ArrayDeque<MovieNode>()
        queue.addLast(start)
        while (queue.isNotEmpty()) {
            val levelSize = queue.size
            levels++
            repeat(levelSize) {
                val node = queue.removeFirst()
                node.left?.let { queue.addLast(it) }
                node.right?.let { queue.addLast(it) }
            }
        }
        return levels
    }

    override fun snapshot(maxDepth: Int): List<TreeSnapshotNode> =
        snapshotLevels(root, maxDepth, { it.left }, { it.right }, { it.movie.title })

    /**
     * Iterative In-Order traversal (Left -> Node -> Right).
     * When the tree is built in [TreeMode.ORDERED], this returns all titles sorted A-Z
     * without running any external sorting algorithm.
     */
    fun inOrderTraversal(): List<Movie> {
        val result = ArrayList<Movie>(nodeCount)
        val stack = ArrayDeque<MovieNode>()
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

    fun clear() {
        root = null
        nodeCount = 0
    }
}
