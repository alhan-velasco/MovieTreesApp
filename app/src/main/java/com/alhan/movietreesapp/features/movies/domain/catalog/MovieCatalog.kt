package com.alhan.movietreesapp.features.movies.domain.catalog

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import kotlin.random.Random

/**
 * Fuente de verdad del catálogo en memoria (lo que el usuario ve), independiente de los
 * motores de benchmark. Indexa por id y por título normalizado para consultas O(1).
 *
 * No es thread-safe: el ViewModel lo usa siempre bajo su Mutex.
 */
class MovieCatalog {
    private val movies = ArrayList<Movie>()
    private val byId = HashMap<Long, Movie>()
    private val byTitleKey = HashMap<String, Movie>()

    var maxId: Long = 0L
        private set

    val size: Int get() = movies.size

    fun isEmpty(): Boolean = movies.isEmpty()

    /** Copia inmutable para pasarla a motores u ordenamientos sin exponer el estado interno. */
    fun all(): List<Movie> = movies.toList()

    fun replaceAll(newMovies: List<Movie>) {
        movies.clear()
        byId.clear()
        byTitleKey.clear()
        maxId = 0L
        newMovies.forEach(::add)
    }

    fun add(movie: Movie) {
        movies.add(movie)
        byId[movie.id] = movie
        byTitleKey[movie.titleKey] = movie
        if (movie.id > maxId) maxId = movie.id
    }

    fun nextId(): Long = maxId + 1

    fun findById(id: Long): Movie? = byId[id]

    fun containsTitle(title: String): Boolean = byTitleKey.containsKey(Movie.normalize(title))

    fun removeByTitle(title: String): Movie? {
        val key = Movie.normalize(title)
        val removed = byTitleKey.remove(key) ?: return null
        movies.removeAll { it.titleKey == key }
        if (byId[removed.id]?.titleKey == key) byId.remove(removed.id)
        return removed
    }

    fun <R : Comparable<R>> topBy(limit: Int, selector: (Movie) -> R): List<Movie> =
        movies.asSequence().sortedByDescending(selector).take(limit).toList()

    fun byGenre(genre: String, limit: Int = BROWSE_LIMIT): List<Movie> =
        movies.asSequence()
            .filter { movie -> movie.genres.any { it.equals(genre, ignoreCase = true) } }
            .sortedByDescending { it.popularity }
            .take(limit)
            .toList()

    fun byYear(year: Int, limit: Int = BROWSE_LIMIT): List<Movie> =
        movies.asSequence()
            .filter { it.releaseYear == year }
            .sortedByDescending { it.popularity }
            .take(limit)
            .toList()

    fun genresPresent(): List<String> =
        movies.asSequence().flatMap { it.genres.asSequence() }.distinct().sorted().toList()

    fun recentYears(limit: Int): List<Int> =
        movies.asSequence()
            .map { it.releaseYear }
            .filter { it in 1920..2030 }
            .distinct()
            .sortedDescending()
            .take(limit)
            .toList()

    fun randomTitles(count: Int, random: Random): List<String> {
        if (movies.isEmpty()) return emptyList()
        return List(count) { movies[random.nextInt(movies.size)].title }
    }

    companion object {
        const val BROWSE_LIMIT = 60

        /**
         * Deja una sola película por título normalizado (la llave de búsqueda de todos los
         * motores), conservando la más popular y el orden de primera aparición.
         *
         * Sin esto, Movies.csv (~2,400 filas repetidas) dejaba N distinto en cada motor:
         * las tablas hash sobrescriben la llave repetida y los árboles/lista la duplican.
         */
        fun deduplicateByTitle(movies: List<Movie>): List<Movie> {
            val best = LinkedHashMap<String, Movie>(movies.size * 2)
            for (movie in movies) {
                val current = best[movie.titleKey]
                if (current == null || movie.popularity > current.popularity) {
                    best[movie.titleKey] = movie
                }
            }
            return ArrayList(best.values)
        }
    }
}
