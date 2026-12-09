package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * Raw sequential list engine backed by an unsorted ArrayList.
 * Search requires a linear O(N) scan; appending at the end is O(1) amortized.
 */
class LinearListEngine : SearchEngineStrategy {
    override val id: EngineId = EngineId.RAW_LIST
    override val displayName: String = "Lista en Bruto (ArrayList)"
    override val searchBigO: String = "O(N)"
    override val insertBigO: String = "O(1) amort."

    private val items: MutableList<Movie> = mutableListOf()

    override fun build(movies: List<Movie>) {
        items.clear()
        items.addAll(movies)
    }

    override fun search(title: String): Pair<Movie?, Int> {
        val key = Movie.normalize(title)
        var steps = 0
        for (i in 0 until items.size) {
            steps++
            val movie = items[i]
            if (movie.titleKey == key) {
                return Pair(movie, steps)
            }
        }
        return Pair(null, steps)
    }

    override fun insert(movie: Movie): Int {
        items.add(movie)
        return 1
    }

    override fun delete(title: String): Boolean {
        val key = Movie.normalize(title)
        for (i in 0 until items.size) {
            if (items[i].titleKey == key) {
                items.removeAt(i)
                return true
            }
        }
        return false
    }

    override fun stats(): EngineStats = EngineStats(
        engineId = id,
        displayName = displayName,
        itemCount = items.size,
        summary = "Arreglo secuencial sin orden (${items.size} registros)"
    )

    override fun clear() {
        items.clear()
    }
}
