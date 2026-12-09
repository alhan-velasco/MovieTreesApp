package com.alhan.movietreesapp.features.movies.domain.sort

import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.domain.model.SortResult
import kotlin.system.measureNanoTime

/**
 * Pure Kotlin implementations of QuickSort, MergeSort, and InsertionSort
 * with comparison counting and nanosecond telemetry.
 */
object MovieSorter {

    fun sort(
        movies: List<Movie>,
        algorithm: SortAlgorithm,
        criterion: SortCriterion
    ): SortResult {
        val comparator = comparatorFor(criterion)
        val buffer = ArrayList(movies)
        var comparisons = 0L

        val timeNs = measureNanoTime {
            comparisons = when (algorithm) {
                SortAlgorithm.QUICK_SORT -> quickSort(buffer, comparator)
                SortAlgorithm.MERGE_SORT -> mergeSort(buffer, comparator)
                SortAlgorithm.INSERTION_SORT -> insertionSort(buffer, comparator)
            }
        }

        return SortResult(
            algorithm = algorithm,
            criterion = criterion,
            sortedMovies = buffer,
            timeNs = timeNs,
            comparisons = comparisons
        )
    }

    /**
     * Órdenes totales (desempate final por id): QuickSort no es estable, así que sin un
     * desempate completo los tres algoritmos podrían devolver órdenes distintos ante empates.
     */
    private fun comparatorFor(criterion: SortCriterion): Comparator<Movie> = when (criterion) {
        SortCriterion.POPULARITY -> compareByDescending<Movie> { it.popularity }.thenBy { it.titleKey }.thenBy { it.id }
        SortCriterion.RATING -> compareByDescending<Movie> { it.voteAverage }.thenByDescending { it.voteCount }.thenBy { it.id }
        SortCriterion.YEAR -> compareByDescending<Movie> { it.releaseDate }.thenByDescending { it.popularity }.thenBy { it.id }
        SortCriterion.TITLE -> compareBy<Movie> { it.titleKey }.thenBy { it.id }
    }

    private fun quickSort(list: MutableList<Movie>, comparator: Comparator<Movie>): Long {
        if (list.size <= 1) return 0L
        var comparisons = 0L

        fun swap(i: Int, j: Int) {
            if (i != j) {
                val tmp = list[i]
                list[i] = list[j]
                list[j] = tmp
            }
        }

        fun medianOfThree(low: Int, high: Int): Movie {
            val mid = low + (high - low) / 2
            comparisons++
            if (comparator.compare(list[mid], list[low]) < 0) swap(low, mid)
            comparisons++
            if (comparator.compare(list[high], list[low]) < 0) swap(low, high)
            comparisons++
            if (comparator.compare(list[high], list[mid]) < 0) swap(mid, high)
            swap(mid, high)
            return list[high]
        }

        fun sortRange(start: Int, end: Int) {
            var low = start
            var high = end
            while (low < high) {
                if (high - low < 12) {
                    // Small-range insertion finish avoids deep recursion overhead
                    for (i in low + 1..high) {
                        val key = list[i]
                        var j = i - 1
                        while (j >= low) {
                            comparisons++
                            if (comparator.compare(list[j], key) > 0) {
                                list[j + 1] = list[j]
                                j--
                            } else {
                                break
                            }
                        }
                        list[j + 1] = key
                    }
                    return
                }

                val pivot = medianOfThree(low, high)
                var i = low - 1
                for (j in low until high) {
                    comparisons++
                    if (comparator.compare(list[j], pivot) <= 0) {
                        i++
                        swap(i, j)
                    }
                }
                val pivotIndex = i + 1
                swap(pivotIndex, high)

                // Tail-recursion elimination: always recurse on smaller partition -> O(log N) stack
                if (pivotIndex - low < high - pivotIndex) {
                    sortRange(low, pivotIndex - 1)
                    low = pivotIndex + 1
                } else {
                    sortRange(pivotIndex + 1, high)
                    high = pivotIndex - 1
                }
            }
        }

        sortRange(0, list.lastIndex)
        return comparisons
    }

    private fun mergeSort(list: MutableList<Movie>, comparator: Comparator<Movie>): Long {
        if (list.size <= 1) return 0L
        var comparisons = 0L
        val aux = ArrayList<Movie>(list)

        fun merge(left: Int, mid: Int, right: Int) {
            for (k in left..right) {
                aux[k] = list[k]
            }
            var i = left
            var j = mid + 1
            var k = left
            while (i <= mid && j <= right) {
                comparisons++
                if (comparator.compare(aux[i], aux[j]) <= 0) {
                    list[k++] = aux[i++]
                } else {
                    list[k++] = aux[j++]
                }
            }
            while (i <= mid) list[k++] = aux[i++]
            while (j <= right) list[k++] = aux[j++]
        }

        fun sortRange(left: Int, right: Int) {
            if (left >= right) return
            val mid = left + (right - left) / 2
            sortRange(left, mid)
            sortRange(mid + 1, right)
            merge(left, mid, right)
        }

        sortRange(0, list.lastIndex)
        return comparisons
    }

    private fun insertionSort(list: MutableList<Movie>, comparator: Comparator<Movie>): Long {
        var comparisons = 0L
        for (i in 1 until list.size) {
            val key = list[i]
            var j = i - 1
            while (j >= 0) {
                comparisons++
                if (comparator.compare(list[j], key) > 0) {
                    list[j + 1] = list[j]
                    j--
                } else {
                    break
                }
            }
            list[j + 1] = key
        }
        return comparisons
    }
}
