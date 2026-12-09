package com.alhan.movietreesapp.features.movies.presentation.state

import com.alhan.movietreesapp.features.movies.domain.engine.BatchEngineSummary
import com.alhan.movietreesapp.features.movies.domain.engine.EngineBuildMetric
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.engine.EngineInsertMetric
import com.alhan.movietreesapp.features.movies.domain.engine.EngineSearchMetric
import com.alhan.movietreesapp.features.movies.domain.engine.EngineStats
import com.alhan.movietreesapp.features.movies.domain.engine.HashTableTelemetry
import com.alhan.movietreesapp.features.movies.domain.engine.ScalingResult
import com.alhan.movietreesapp.features.movies.domain.library.DiaryEntry
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.domain.model.SortResult
import com.alhan.movietreesapp.features.movies.domain.tree.TreeSnapshotNode

enum class CineTab(val label: String) {
    FILMS("Films"),
    SEARCH("Search"),
    ADD("Add"),
    LAB("Lab"),
    PROFILE("velasco04")
}

enum class SearchFilterMode(val label: String) {
    EXACT_TITLE("Título exacto"),
    GENRE("Género"),
    YEAR("Año")
}

data class StressTestSummary(
    val insertedCount: Int,
    val totalTimeMs: Double,
    val rehashesTriggered: Int,
    val loadFactorBefore: Double,
    val loadFactorAfter: Double,
    val bstHeightBefore: Int,
    val bstHeightAfter: Int,
    val avlHeightBefore: Int,
    val avlHeightAfter: Int
)

data class MovieUiState(
    val isLoading: Boolean = false,
    val activeTab: CineTab = CineTab.FILMS,
    val isAddFilmModalOpen: Boolean = false,
    val selectedMovieDetail: Movie? = null,
    val engineCount: Int = 0,
    val totalLoaded: Int = 0,
    val duplicatesRemoved: Int = 0,
    val bstHeight: Int = 0,
    val theoreticalLog2N: Double = 0.0,
    val csvLoadTimeMs: Double = 0.0,
    val buildMetrics: List<EngineBuildMetric> = emptyList(),
    val engineStats: List<EngineStats> = emptyList(),
    val hashTelemetry: HashTableTelemetry? = null,

    // Tab 1: Films (BST In-Order + Sorting)
    val inOrderMovies: List<Movie> = emptyList(),
    val inOrderTimeNs: Long = 0L,
    val topPopularMovies: List<Movie> = emptyList(),
    val recentMovies: List<Movie> = emptyList(),
    val activeSortAlgorithm: SortAlgorithm = SortAlgorithm.QUICK_SORT,
    val activeSortCriterion: SortCriterion = SortCriterion.POPULARITY,
    val lastSortResult: SortResult? = null,
    val isSorting: Boolean = false,

    // Tab 2: Search (benchmark simultáneo + filtros de exploración)
    val searchQuery: String = "UNABOMBER",
    val searchFilterMode: SearchFilterMode = SearchFilterMode.EXACT_TITLE,
    val selectedGenreFilter: String = "Thriller",
    val selectedYearFilter: Int = 2026,
    val availableGenres: List<String> = Movie.ALL_GENRE_NAMES,
    val availableYears: List<Int> = listOf(2026, 2025, 2024, 2023, 2022, 2020, 2019, 2010),
    val filteredBrowseMovies: List<Movie> = emptyList(),
    val searchResult: Movie? = null,
    val searchMetrics: List<EngineSearchMetric> = emptyList(),
    val isTelemetryExpanded: Boolean = true,

    // Tab 3: Add Film + Stress Test
    val insertMetrics: List<EngineInsertMetric> = emptyList(),
    val lastInsertedMovie: Movie? = null,
    val isStressRunning: Boolean = false,
    val stressTestSummary: StressTestSummary? = null,

    // Tab 4: Lab (suite batch, crecimiento con N, forma de los árboles)
    val isBatchRunning: Boolean = false,
    val batchSummaries: List<BatchEngineSummary> = emptyList(),
    val isScalingRunning: Boolean = false,
    val scalingResult: ScalingResult? = null,
    val treeSnapshots: Map<EngineId, List<TreeSnapshotNode>> = emptyMap(),

    // Tab 5: Profile (Favoritas, Watchlist FIFO, Diario LIFO, distribución de estrellas)
    val favoriteMovies: List<Movie> = emptyList(),
    val watchlistMovies: List<Movie> = emptyList(),
    val diaryEntries: List<DiaryEntry> = emptyList(),
    val starDistribution: Map<Double, Int> = emptyMap(),

    val operationMessage: String = ""
)
