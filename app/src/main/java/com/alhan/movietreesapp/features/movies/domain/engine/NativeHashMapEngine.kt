package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * Strategy adapter backed by Kotlin/JVM's native [HashMap] for direct baseline comparison
 * against [CustomHashTableEngine], BSTs, and sequential scans.
 */
class NativeHashMapEngine : SearchEngineStrategy {
    override val id: EngineId = EngineId.NATIVE_HASH
    override val displayName: String = "HashMap Nativo (JVM)"
    override val searchBigO: String = "O(1) prom."
    override val insertBigO: String = "O(1) amort."

    private var map: HashMap<String, Movie> = HashMap()

    override fun build(movies: List<Movie>) {
        map = HashMap((movies.size / 0.75f).toInt().coerceAtLeast(16))
        for (movie in movies) {
            map[movie.titleKey] = movie
        }
    }

    override fun search(title: String): Pair<Movie?, Int> {
        val movie = map[Movie.normalize(title)]
        return Pair(movie, 1)
    }

    override fun insert(movie: Movie): Int {
        map[movie.titleKey] = movie
        return 1
    }

    override fun delete(title: String): Boolean = map.remove(Movie.normalize(title)) != null

    override fun stats(): EngineStats = EngineStats(
        engineId = id,
        displayName = displayName,
        itemCount = map.size,
        summary = "HashMap nativo JVM (${map.size} entradas, O(1) promedio)"
    )

    override fun clear() {
        map.clear()
    }
}
