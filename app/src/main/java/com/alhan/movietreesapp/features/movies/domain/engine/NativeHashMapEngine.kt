package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * Strategy adapter backed by Kotlin/JVM's native [HashMap] for direct baseline comparison
 * against [CustomHashTableEngine], BSTs, and sequential scans.
 *
 * Es una caja negra: no podemos ver cuántos eslabones (o nodos de árbol, desde Java 8)
 * recorre internamente, así que no reporta pasos ([countsSteps] = false) y solo se
 * compara por tiempo. Reportar "1 paso" fijo sería inventar el dato.
 */
class NativeHashMapEngine : SearchEngineStrategy {
    override val id: EngineId = EngineId.NATIVE_HASH
    override val displayName: String = "HashMap Nativo (JVM)"
    override val searchBigO: String = "O(1) prom."
    override val insertBigO: String = "O(1) amort."
    override val countsSteps: Boolean = false

    private var map: HashMap<String, Movie> = HashMap()

    override fun build(movies: List<Movie>) {
        map = HashMap((movies.size / 0.75f).toInt().coerceAtLeast(16))
        for (movie in movies) {
            map[movie.titleKey] = movie
        }
    }

    override fun search(title: String): Pair<Movie?, Int> =
        Pair(map[Movie.normalize(title)], 0)

    override fun insert(movie: Movie): Int {
        map[movie.titleKey] = movie
        return 0
    }

    override fun delete(title: String): Boolean = map.remove(Movie.normalize(title)) != null

    override fun stats(): EngineStats = EngineStats(
        engineId = id,
        displayName = displayName,
        itemCount = map.size,
        summary = "HashMap nativo JVM (${map.size} entradas, pasos internos no observables)"
    )

    override fun clear() {
        map.clear()
    }
}
