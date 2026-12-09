package com.alhan.movietreesapp.features.movies.domain.model

enum class SortAlgorithm(
    val displayName: String,
    val complexityLabel: String
) {
    QUICK_SORT("QuickSort", "O(N log N) prom."),
    MERGE_SORT("MergeSort", "O(N log N) estricto"),
    INSERTION_SORT("InsertionSort", "O(N²) cuadrático")
}

enum class SortCriterion(val displayName: String) {
    POPULARITY("Popularidad"),
    RATING("Rating"),
    YEAR("Año"),
    TITLE("Título A-Z")
}

data class SortResult(
    val algorithm: SortAlgorithm,
    val criterion: SortCriterion,
    val sortedMovies: List<Movie>,
    val timeNs: Long,
    val comparisons: Long
) {
    val timeMs: Double get() = timeNs / 1_000_000.0
}
