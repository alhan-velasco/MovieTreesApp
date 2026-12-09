package com.alhan.movietreesapp.features.movies.domain.library

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.structures.MovieQueue
import com.alhan.movietreesapp.features.movies.domain.structures.MovieStack

data class DiaryEntry(
    val movie: Movie,
    val userStars: Double,
    val actionLabel: String,
    val entryOrder: Int
)

/** Vista inmutable de la biblioteca para la UI. [diary] va de la cima al fondo de la pila. */
data class LibrarySnapshot(
    val favorites: List<Movie>,
    val watchlist: List<Movie>,
    val diary: List<DiaryEntry>,
    val starDistribution: Map<Double, Int>
)

/**
 * Perfil del usuario: Favoritas (máx. [maxFavorites]), Watchlist sobre una cola FIFO real
 * ([MovieQueue]) y Diario sobre una pila LIFO real ([MovieStack]).
 *
 * No es thread-safe: el ViewModel lo usa siempre bajo su Mutex.
 */
class UserLibrary(private val maxFavorites: Int = DEFAULT_MAX_FAVORITES) {

    private val watchlist = MovieQueue<Movie>()
    private val diary = MovieStack<DiaryEntry>()
    private val favorites = ArrayList<Movie>()
    private var sequence = 0

    fun isFavorite(movie: Movie): Boolean = favorites.any { it.id == movie.id }

    fun isInWatchlist(movie: Movie): Boolean = watchlist.any { it.id == movie.id }

    /** @return false si la película ya estaba en la Watchlist. */
    fun enqueue(movie: Movie): Boolean {
        if (isInWatchlist(movie)) return false
        watchlist.enqueue(movie)
        return true
    }

    /** Dequeue FIFO de la Watchlist y push LIFO al Diario. */
    fun watchNext(): Movie? {
        val next = watchlist.dequeue() ?: return null
        push(next, next.starRating, LABEL_FROM_WATCHLIST)
        return next
    }

    /** Registra una película vista: la saca de la Watchlist si estaba. */
    fun logWatched(movie: Movie, stars: Double): DiaryEntry {
        watchlist.removeIf { it.id == movie.id }
        return push(movie, stars, LABEL_WATCHED)
    }

    /** Registra una consulta, sin repetir si ya es la cima de la pila. */
    fun logConsulted(movie: Movie): Boolean {
        if (diary.peek()?.movie?.id == movie.id) return false
        push(movie, movie.starRating, LABEL_CONSULTED)
        return true
    }

    fun popDiary(): DiaryEntry? = diary.pop()

    /**
     * Alterna la favorita. Al agregar con la lista llena se descarta la más antigua.
     * @return true si quedó como favorita.
     */
    fun toggleFavorite(movie: Movie): Boolean {
        if (favorites.removeAll { it.id == movie.id }) return false
        if (favorites.size >= maxFavorites) favorites.removeAt(favorites.lastIndex)
        favorites.add(0, movie)
        return true
    }

    /** La película se borró del catálogo: fuera de Favoritas y Watchlist. El Diario es historial y se conserva. */
    fun forget(titleKey: String) {
        favorites.removeAll { it.titleKey == titleKey }
        watchlist.removeIf { it.titleKey == titleKey } // enqueue() impide repetidos
    }

    /** Datos de demostración para el primer arranque. */
    fun seed(topPopular: List<Movie>) {
        clear()
        topPopular.take(maxFavorites).forEach { favorites.add(it) }
        topPopular.drop(4).take(4).forEach { watchlist.enqueue(it) }
        val seedRatings = listOf(3.0, 3.5, 4.0, 4.5, 5.0, 4.0)
        topPopular.drop(8).take(6).forEachIndexed { idx, movie ->
            push(movie, seedRatings.getOrElse(idx) { movie.starRating }, LABEL_WATCHED)
        }
    }

    fun snapshot(): LibrarySnapshot {
        val diaryList = diary.toList()
        return LibrarySnapshot(
            favorites = favorites.toList(),
            watchlist = watchlist.toList(),
            diary = diaryList,
            starDistribution = starDistribution(diaryList)
        )
    }

    /** Solo ids y datos propios del usuario: las películas se resuelven contra el catálogo al restaurar. */
    fun export(): LibraryRecord = LibraryRecord(
        favoriteIds = favorites.map { it.id },
        watchlistIds = watchlist.toList().map { it.id },
        diaryBottomToTop = diary.toList().asReversed().map {
            StoredDiaryEntry(it.movie.id, it.userStars, it.actionLabel, it.entryOrder)
        },
        sequence = sequence
    )

    /** Reconstruye desde [record]; las películas que ya no existen en el catálogo se descartan. */
    fun restore(record: LibraryRecord, lookup: (Long) -> Movie?) {
        clear()
        record.favoriteIds.asSequence().mapNotNull(lookup).take(maxFavorites).forEach { favorites.add(it) }
        record.watchlistIds.asSequence().mapNotNull(lookup).forEach { watchlist.enqueue(it) }
        for (stored in record.diaryBottomToTop) {
            val movie = lookup(stored.movieId) ?: continue
            diary.push(DiaryEntry(movie, stored.stars, stored.label, stored.order))
        }
        sequence = maxOf(record.sequence, record.diaryBottomToTop.maxOfOrNull { it.order } ?: 0)
    }

    fun clear() {
        watchlist.clear()
        diary.clear()
        favorites.clear()
        sequence = 0
    }

    private fun push(movie: Movie, stars: Double, label: String): DiaryEntry {
        sequence++
        val entry = DiaryEntry(movie, stars, label, sequence)
        diary.push(entry)
        return entry
    }

    companion object {
        const val DEFAULT_MAX_FAVORITES = 4
        const val LABEL_WATCHED = "Vista"
        const val LABEL_CONSULTED = "Consultada"
        const val LABEL_FROM_WATCHLIST = "Watchlist → Vista"

        val STAR_BUCKETS: List<Double> = listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0)

        fun starDistribution(entries: List<DiaryEntry>): Map<Double, Int> {
            val buckets = STAR_BUCKETS.associateWith { 0 }.toMutableMap()
            for (entry in entries) {
                val key = ((entry.userStars * 2.0).toInt() / 2.0).coerceIn(0.5, 5.0)
                buckets[key] = (buckets[key] ?: 0) + 1
            }
            return buckets
        }
    }
}
