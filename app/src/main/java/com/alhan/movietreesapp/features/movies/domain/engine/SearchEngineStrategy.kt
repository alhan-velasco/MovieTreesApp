package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie

/**
 * Common Strategy contract for every in-memory data structure engine.
 * Allows the benchmark coordinator and ViewModel to swap or run engines
 * simultaneously without branching on concrete types.
 *
 * "Pasos" = nodos / celdas / eslabones visitados por la operación. Solo los motores
 * implementados a mano pueden contarlos; ver [countsSteps].
 */
interface SearchEngineStrategy {
    val id: EngineId
    val displayName: String
    val searchBigO: String
    val insertBigO: String

    /**
     * false para estructuras de caja negra (p. ej. java.util.HashMap), cuyas colisiones
     * internas no son observables: sus pasos no se comparan, solo su tiempo.
     */
    val countsSteps: Boolean get() = true

    fun build(movies: List<Movie>)
    fun search(title: String): Pair<Movie?, Int>

    /** Devuelve los pasos de la inserción en sí, sin incluir trabajo de mantenimiento. */
    fun insert(movie: Movie): Int
    fun delete(title: String): Boolean
    fun stats(): EngineStats
    fun clear()

    /**
     * Elementos reubicados por un rehash disparado en la última inserción (0 si no hubo).
     * Se reporta aparte de [insert] para no mezclar el coste amortizado con el de la operación.
     */
    fun lastInsertRehashCost(): Int = 0
}
