package com.alhan.movietreesapp.features.movies.domain.engine

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.structures.CustomHashTable
import java.util.Locale

/**
 * Strategy adapter around [CustomHashTable] exposing separate-chaining collision
 * and rehashing metrics alongside O(1) average lookup telemetry.
 */
class CustomHashTableEngine : SearchEngineStrategy {
    override val id: EngineId = EngineId.CUSTOM_HASH
    override val displayName: String = "Tabla Hash Propia"
    override val searchBigO: String = "O(1) prom."
    override val insertBigO: String = "O(1) / Rehash"

    private val table = CustomHashTable()

    override fun build(movies: List<Movie>) {
        table.build(movies)
    }

    override fun search(title: String): Pair<Movie?, Int> = table.get(title)

    override fun insert(movie: Movie): Int = table.put(movie).steps

    override fun didLastInsertRehash(): Boolean = table.lastInsertRehashed

    override fun delete(title: String): Boolean = table.remove(title)

    fun telemetry(): HashTableTelemetry = table.telemetry()

    override fun stats(): EngineStats {
        val t = table.telemetry()
        return EngineStats(
            engineId = id,
            displayName = displayName,
            itemCount = t.size,
            hashTelemetry = t,
            summary = "α=${String.format(Locale.US, "%.2f", t.loadFactor)} · ${t.capacity} buckets · ${t.rehashCount} rehashes"
        )
    }

    override fun clear() {
        table.clear()
    }
}
