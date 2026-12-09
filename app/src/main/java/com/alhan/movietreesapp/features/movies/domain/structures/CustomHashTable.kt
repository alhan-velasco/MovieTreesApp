package com.alhan.movietreesapp.features.movies.domain.structures

import com.alhan.movietreesapp.features.movies.domain.engine.HashTableTelemetry
import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * Custom Hash Table implemented from scratch using separate chaining (linked buckets),
 * polynomial rolling hash on normalized movie title, and automatic dynamic rehashing
 * whenever load factor alpha exceeds [maxLoadFactor] (0.75).
 */
class CustomHashTable(
    initialCapacity: Int = DEFAULT_INITIAL_CAPACITY,
    val maxLoadFactor: Double = DEFAULT_MAX_LOAD_FACTOR
) {
    private class HashNode(
        val key: String,
        var movie: Movie,
        var next: HashNode? = null
    )

    /**
     * [steps]: eslabones visitados para colocar la llave.
     * [rehashSteps]: nodos reubicados por un rehash previo a la inserción (0 si no hubo).
     * Se reportan por separado: el rehash es coste amortizado, no parte de la búsqueda del hueco.
     */
    data class PutResult(
        val steps: Int,
        val rehashSteps: Int
    ) {
        val rehashed: Boolean get() = rehashSteps > 0
    }

    private var buckets: Array<HashNode?> = arrayOfNulls(initialCapacity.coerceAtLeast(8))
    var size: Int = 0
        private set
    var totalCollisions: Int = 0
        private set
    var rehashCount: Int = 0
        private set
    var lastInsertRehashSteps: Int = 0
        private set

    val capacity: Int
        get() = buckets.size

    fun build(movies: List<Movie>) {
        clear()
        for (movie in movies) {
            put(movie)
        }
    }

    fun put(movie: Movie): PutResult {
        val key = movie.titleKey
        var rehashSteps = 0

        if ((size + 1).toDouble() / buckets.size > maxLoadFactor) {
            rehashSteps = rehash()
        }

        val index = bucketIndex(key, buckets.size)
        var current = buckets[index]
        var steps = 1
        if (current == null) {
            buckets[index] = HashNode(key, movie)
            size++
        } else {
            // Bucket ocupado: recorrer la cadena; si la llave existe se reemplaza,
            // si no, se encadena al final y cuenta como colisión.
            steps = 0
            while (current != null) {
                steps++
                if (current.key == key) {
                    current.movie = movie
                    break
                }
                if (current.next == null) {
                    totalCollisions++
                    current.next = HashNode(key, movie)
                    size++
                    break
                }
                current = current.next
            }
        }

        lastInsertRehashSteps = rehashSteps
        return PutResult(steps = steps, rehashSteps = rehashSteps)
    }

    fun get(title: String): Pair<Movie?, Int> {
        val key = Movie.normalize(title)
        val index = bucketIndex(key, buckets.size)
        var current = buckets[index]
        if (current == null) return Pair(null, 1)

        var steps = 0
        while (current != null) {
            steps++
            if (current.key == key) {
                return Pair(current.movie, steps)
            }
            current = current.next
        }
        return Pair(null, steps)
    }

    fun remove(title: String): Boolean {
        val key = Movie.normalize(title)
        val index = bucketIndex(key, buckets.size)
        var current = buckets[index]
        var prev: HashNode? = null

        while (current != null) {
            if (current.key == key) {
                if (prev == null) {
                    buckets[index] = current.next
                } else {
                    prev.next = current.next
                }
                size--
                return true
            }
            prev = current
            current = current.next
        }
        return false
    }

    private fun rehash(): Int {
        val oldBuckets = buckets
        val newCapacity = oldBuckets.size * 2
        val newBuckets = arrayOfNulls<HashNode?>(newCapacity)
        var rehashSteps = 0
        var newCollisions = 0

        for (head in oldBuckets) {
            var node = head
            while (node != null) {
                val nextNode = node.next
                node.next = null
                val newIndex = bucketIndex(node.key, newCapacity)
                val existingHead = newBuckets[newIndex]
                if (existingHead != null) {
                    newCollisions++
                }
                node.next = existingHead
                newBuckets[newIndex] = node
                rehashSteps++
                node = nextNode
            }
        }

        buckets = newBuckets
        totalCollisions += newCollisions
        rehashCount++
        return rehashSteps
    }

    fun telemetry(): HashTableTelemetry {
        var longest = 0
        var occupied = 0
        for (head in buckets) {
            if (head != null) {
                occupied++
                var len = 0
                var curr: HashNode? = head
                while (curr != null) {
                    len++
                    curr = curr.next
                }
                if (len > longest) longest = len
            }
        }
        return HashTableTelemetry(
            size = size,
            capacity = buckets.size,
            loadFactor = if (buckets.isEmpty()) 0.0 else size.toDouble() / buckets.size,
            maxLoadFactor = maxLoadFactor,
            totalCollisions = totalCollisions,
            longestBucket = longest,
            occupiedBuckets = occupied,
            rehashCount = rehashCount
        )
    }

    fun clear() {
        buckets = arrayOfNulls(DEFAULT_INITIAL_CAPACITY)
        size = 0
        totalCollisions = 0
        rehashCount = 0
        lastInsertRehashSteps = 0
    }

    private fun bucketIndex(key: String, tableCapacity: Int): Int {
        var hash = 0
        for (i in 0 until key.length) {
            hash = hash * 31 + key[i].code
        }
        return (hash and 0x7FFFFFFF) % tableCapacity
    }

    companion object {
        const val DEFAULT_INITIAL_CAPACITY = 16
        const val DEFAULT_MAX_LOAD_FACTOR = 0.75
    }
}
