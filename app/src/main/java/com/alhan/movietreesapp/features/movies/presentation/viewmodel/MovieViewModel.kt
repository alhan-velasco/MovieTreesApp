package com.alhan.movietreesapp.features.movies.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alhan.movietreesapp.features.movies.domain.catalog.MovieCatalog
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.engine.EngineInsertMetric
import com.alhan.movietreesapp.features.movies.domain.engine.EngineRanking
import com.alhan.movietreesapp.features.movies.domain.engine.EngineStats
import com.alhan.movietreesapp.features.movies.domain.engine.HashTableTelemetry
import com.alhan.movietreesapp.features.movies.domain.engine.MovieBenchmarkEngine
import com.alhan.movietreesapp.features.movies.domain.engine.ScalingBenchmark
import com.alhan.movietreesapp.features.movies.domain.library.LibrarySnapshot
import com.alhan.movietreesapp.features.movies.domain.library.UserLibrary
import com.alhan.movietreesapp.features.movies.domain.library.UserLibraryStore
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.domain.repository.MovieRepository
import com.alhan.movietreesapp.features.movies.domain.sort.MovieSorter
import com.alhan.movietreesapp.features.movies.domain.tree.TreeSnapshotNode
import com.alhan.movietreesapp.features.movies.presentation.state.CineTab
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.features.movies.presentation.state.SearchFilterMode
import com.alhan.movietreesapp.features.movies.presentation.state.StressTestSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale
import kotlin.random.Random
import kotlin.system.measureNanoTime

/**
 * Orquesta la pantalla. La lógica vive en el dominio:
 *  - [MovieCatalog]: qué películas existen, filtros y rankings.
 *  - [MovieBenchmarkEngine] / [ScalingBenchmark]: los motores y sus mediciones.
 *  - [UserLibrary] + [UserLibraryStore]: Favoritas, Watchlist y Diario, persistidos.
 *
 * Concurrencia: todo acceso a catálogo, biblioteca o motores ocurre dentro de [mutex] y
 * fuera del hilo principal ([launchLocked]). Las funciones que solo cambian estado de UI
 * (pestaña, texto de búsqueda...) actualizan [_uiState] directamente, que es atómico.
 */
class MovieViewModel(
    private val repository: MovieRepository,
    private val benchmarkEngine: MovieBenchmarkEngine,
    private val scalingBenchmark: ScalingBenchmark,
    private val libraryStore: UserLibraryStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieUiState(engineCount = benchmarkEngine.engineCount))
    val uiState: StateFlow<MovieUiState> = _uiState.asStateFlow()

    private val mutex = Mutex()
    private val catalog = MovieCatalog()
    private val library = UserLibrary()

    init {
        loadDataset()
    }

    private fun launchLocked(block: suspend () -> Unit): Job =
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock { block() }
        }

    // --- Estado puramente de UI (sin datos compartidos) ---

    fun selectTab(tab: CineTab) {
        if (tab == CineTab.ADD) {
            _uiState.update { it.copy(isAddFilmModalOpen = true) }
        } else {
            _uiState.update { it.copy(activeTab = tab) }
        }
    }

    fun setAddFilmModalOpen(open: Boolean) {
        _uiState.update { it.copy(isAddFilmModalOpen = open) }
    }

    fun toggleTelemetryExpanded() {
        _uiState.update { it.copy(isTelemetryExpanded = !it.isTelemetryExpanded) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun dismissMovieDetail() {
        _uiState.update { it.copy(selectedMovieDetail = null) }
    }

    fun inspectMovie(movie: Movie) {
        _uiState.update { it.copy(selectedMovieDetail = movie) }
        searchMovie(movie.title, pushConsultToDiary = true, openDetail = true)
    }

    // --- Carga ---

    fun loadDataset() {
        launchLocked {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    operationMessage = "Cargando CSV y construyendo ${benchmarkEngine.engineCount} motores en paralelo..."
                )
            }

            try {
                val loadStart = System.nanoTime()
                val loaded = repository.loadMovies()
                val csvTimeMs = (System.nanoTime() - loadStart) / 1_000_000.0

                catalog.replaceAll(loaded.movies)
                val builds = benchmarkEngine.buildAll(loaded.movies)
                restoreOrSeedLibrary()

                val initialSort = MovieSorter.sort(
                    movies = loaded.movies,
                    algorithm = SortAlgorithm.QUICK_SORT,
                    criterion = SortCriterion.POPULARITY
                )
                val genres = catalog.genresPresent().ifEmpty { Movie.ALL_GENRE_NAMES }
                val years = catalog.recentYears(15).ifEmpty { listOf(2026, 2025, 2024, 2023) }
                val defaultGenre = genres.first()
                val defaultYear = years.first()
                val browse = browseFor(_uiState.value.searchFilterMode, defaultGenre, defaultYear)
                val engines = captureEngineState()
                val lib = library.snapshot()

                _uiState.update {
                    it.withEngines(engines).withLibrary(lib).copy(
                        isLoading = false,
                        csvLoadTimeMs = csvTimeMs,
                        duplicatesRemoved = loaded.duplicatesRemoved,
                        buildMetrics = builds,
                        activeSortAlgorithm = SortAlgorithm.QUICK_SORT,
                        activeSortCriterion = SortCriterion.POPULARITY,
                        lastSortResult = initialSort,
                        availableGenres = genres,
                        availableYears = years,
                        selectedGenreFilter = defaultGenre,
                        selectedYearFilter = defaultYear,
                        filteredBrowseMovies = browse,
                        searchResult = null,
                        searchMetrics = emptyList(),
                        insertMetrics = emptyList(),
                        lastInsertedMovie = null,
                        batchSummaries = emptyList(),
                        stressTestSummary = null,
                        scalingResult = null,
                        operationMessage = "${catalog.size} películas cargadas en ${benchmarkEngine.engineCount} motores " +
                            "(${loaded.duplicatesRemoved} títulos duplicados descartados)."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Captura también StackOverflowError / OutOfMemoryError para que la app
                // muestre el error en pantalla en lugar de cerrarse.
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        operationMessage = "Error al cargar: ${e.message ?: e::class.simpleName}"
                    )
                }
            }
        }
    }

    private fun restoreOrSeedLibrary() {
        val record = runCatching { libraryStore.load() }.getOrNull()
        if (record != null) {
            library.restore(record, catalog::findById)
        } else {
            library.seed(catalog.topBy(TOP_LIST_SIZE) { it.popularity })
            persistLibrary()
        }
    }

    // --- Films ---

    fun sortCatalog(algorithm: SortAlgorithm, criterion: SortCriterion) {
        launchLocked {
            if (catalog.isEmpty()) return@launchLocked
            _uiState.update {
                it.copy(isSorting = true, activeSortAlgorithm = algorithm, activeSortCriterion = criterion)
            }
            try {
                val result = MovieSorter.sort(catalog.all(), algorithm, criterion)
                _uiState.update {
                    it.copy(
                        lastSortResult = result,
                        operationMessage = "${algorithm.displayName} ordenó ${result.sortedMovies.size} títulos en ${fmt(result.timeMs, 2)} ms."
                    )
                }
            } finally {
                _uiState.update { it.copy(isSorting = false) }
            }
        }
    }

    // --- Search: filtros ---

    fun setSearchFilterMode(mode: SearchFilterMode) {
        _uiState.update { it.copy(searchFilterMode = mode) }
        refreshBrowse()
    }

    fun selectGenreFilter(genre: String) {
        _uiState.update { it.copy(selectedGenreFilter = genre, searchFilterMode = SearchFilterMode.GENRE) }
        refreshBrowse()
    }

    fun selectYearFilter(year: Int) {
        _uiState.update { it.copy(selectedYearFilter = year, searchFilterMode = SearchFilterMode.YEAR) }
        refreshBrowse()
    }

    /** Filtra fuera del hilo principal y descarta el resultado si el usuario ya cambió de filtro. */
    private fun refreshBrowse() {
        launchLocked {
            val requested = _uiState.value
            val list = browseFor(requested.searchFilterMode, requested.selectedGenreFilter, requested.selectedYearFilter)
            _uiState.update { current ->
                val sameFilter = current.searchFilterMode == requested.searchFilterMode &&
                    current.selectedGenreFilter == requested.selectedGenreFilter &&
                    current.selectedYearFilter == requested.selectedYearFilter
                if (sameFilter) current.copy(filteredBrowseMovies = list) else current
            }
        }
    }

    private fun browseFor(mode: SearchFilterMode, genre: String, year: Int): List<Movie> = when (mode) {
        SearchFilterMode.EXACT_TITLE -> emptyList()
        SearchFilterMode.GENRE -> catalog.byGenre(genre)
        SearchFilterMode.YEAR -> catalog.byYear(year)
    }

    // --- Search: consulta simultánea ---

    fun searchMovie(
        title: String,
        pushConsultToDiary: Boolean = true,
        openDetail: Boolean = false
    ) {
        if (title.isBlank()) return
        launchLocked {
            val metrics = benchmarkEngine.searchAll(title).sortedWith(EngineRanking.search)
            val found = metrics.firstNotNullOfOrNull { it.foundMovie }

            if (found != null && pushConsultToDiary && library.logConsulted(found)) {
                persistLibrary()
            }
            val lib = library.snapshot()

            _uiState.update {
                it.withLibrary(lib).copy(
                    searchQuery = title,
                    searchResult = found,
                    searchMetrics = metrics,
                    selectedMovieDetail = if (openDetail && found != null) found else it.selectedMovieDetail,
                    operationMessage = if (found != null) {
                        "Búsqueda simultánea completada en ${metrics.size} motores."
                    } else {
                        "Película \"$title\" no encontrada en ningún motor."
                    }
                )
            }
        }
    }

    // --- Add / Delete / Stress ---

    fun benchmarkInsert(
        title: String,
        year: Int = 2026,
        genre: String = "Sci-Fi",
        rating5: Double = 4.0,
        overview: String = "",
        posterUrl: String = ""
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        launchLocked {
            if (catalog.containsTitle(cleanTitle)) {
                _uiState.update {
                    it.copy(operationMessage = "Ya existe una película titulada \"$cleanTitle\". No se insertó.")
                }
                return@launchLocked
            }

            val newMovie = Movie(
                id = catalog.nextId(),
                title = cleanTitle,
                popularity = 95.0,
                voteAverage = (rating5 * 2.0).coerceIn(1.0, 10.0),
                voteCount = 1,
                releaseDate = "${year.coerceIn(1900, 2030)}-06-15",
                overview = overview.trim(),
                originalLanguage = "es",
                genreIds = listOfNotNull(Movie.genreIdForName(genre)),
                genres = listOf(genre),
                posterUrl = posterUrl.trim().takeIf { it.startsWith("http") }
            )

            val metrics = benchmarkEngine.insertAll(newMovie).sortedWith(EngineRanking.insert)
            catalog.add(newMovie)

            publishAfterMutation(
                insertMetrics = metrics,
                lastInserted = newMovie,
                message = "Película '${newMovie.title}' insertada en paralelo en ${metrics.size} motores."
            )
        }
    }

    fun runStressInsert(count: Int = 250) {
        launchLocked {
            _uiState.update { it.copy(isStressRunning = true) }
            try {
                val hashBefore = benchmarkEngine.hashTelemetry()
                val statsBefore = benchmarkEngine.allStats()
                val genres = Movie.ALL_GENRE_NAMES
                var lastMetrics: List<EngineInsertMetric> = emptyList()
                var lastMovie: Movie? = null

                // Títulos secuenciales a propósito: llegan ya ordenados, el peor caso del
                // BST sin balancear (crece como lista) frente al AVL (se mantiene en log N).
                val totalNs = measureNanoTime {
                    repeat(count) { idx ->
                        val id = catalog.nextId()
                        var title = "CineBench Stress #$id"
                        if (catalog.containsTitle(title)) title += " (${System.nanoTime()})"
                        val genre = genres[idx % genres.size]
                        val movie = Movie(
                            id = id,
                            title = title,
                            popularity = 40.0 + (idx % 60),
                            voteAverage = 6.0 + (idx % 4),
                            voteCount = 10 + idx,
                            releaseDate = "${2015 + (idx % 12)}-05-10",
                            overview = "Registro sintético de prueba de estrés en RAM.",
                            genreIds = listOfNotNull(Movie.genreIdForName(genre)),
                            genres = listOf(genre)
                        )
                        lastMetrics = benchmarkEngine.insertAll(movie)
                        catalog.add(movie)
                        lastMovie = movie
                    }
                }

                val hashAfter = benchmarkEngine.hashTelemetry()
                val statsAfter = benchmarkEngine.allStats()
                val rehashes = (hashAfter?.rehashCount ?: 0) - (hashBefore?.rehashCount ?: 0)

                val summary = StressTestSummary(
                    insertedCount = count,
                    totalTimeMs = totalNs / 1_000_000.0,
                    rehashesTriggered = rehashes,
                    loadFactorBefore = hashBefore?.loadFactor ?: 0.0,
                    loadFactorAfter = hashAfter?.loadFactor ?: 0.0,
                    bstHeightBefore = statsBefore.heightOf(EngineId.BST_ORDERED),
                    bstHeightAfter = statsAfter.heightOf(EngineId.BST_ORDERED),
                    avlHeightBefore = statsBefore.heightOf(EngineId.AVL_BALANCED),
                    avlHeightAfter = statsAfter.heightOf(EngineId.AVL_BALANCED)
                )

                publishAfterMutation(
                    insertMetrics = lastMetrics.sortedWith(EngineRanking.insert),
                    lastInserted = lastMovie,
                    stressSummary = summary,
                    message = "Estrés: +$count películas insertadas en ${fmt(summary.totalTimeMs, 1)} ms ($rehashes rehashes)."
                )
            } finally {
                _uiState.update { it.copy(isStressRunning = false) }
            }
        }
    }

    fun deleteMovie(title: String) {
        if (title.isBlank()) return
        launchLocked {
            val deleted = benchmarkEngine.deleteAll(title)
            if (deleted) {
                catalog.removeByTitle(title)
                library.forget(Movie.normalize(title))
                persistLibrary()
            }
            val engines = captureEngineState()
            val lib = library.snapshot()
            val current = _uiState.value
            val browse = browseFor(current.searchFilterMode, current.selectedGenreFilter, current.selectedYearFilter)

            _uiState.update {
                it.withEngines(engines).withLibrary(lib).copy(
                    filteredBrowseMovies = browse,
                    searchResult = if (deleted) null else it.searchResult,
                    selectedMovieDetail = if (deleted) null else it.selectedMovieDetail,
                    operationMessage = if (deleted) {
                        "Película \"$title\" eliminada de los ${benchmarkEngine.engineCount} motores."
                    } else {
                        "Título no encontrado."
                    }
                )
            }
        }
    }

    private fun publishAfterMutation(
        insertMetrics: List<EngineInsertMetric>,
        lastInserted: Movie?,
        stressSummary: StressTestSummary? = _uiState.value.stressTestSummary,
        message: String
    ) {
        val engines = captureEngineState()
        val current = _uiState.value
        val browse = browseFor(current.searchFilterMode, current.selectedGenreFilter, current.selectedYearFilter)
        _uiState.update {
            it.withEngines(engines).copy(
                filteredBrowseMovies = browse,
                insertMetrics = insertMetrics,
                lastInsertedMovie = lastInserted,
                stressTestSummary = stressSummary,
                operationMessage = message
            )
        }
    }

    // --- Lab ---

    fun runBatch1000() {
        launchLocked {
            if (catalog.isEmpty()) return@launchLocked
            _uiState.update { it.copy(isBatchRunning = true) }
            try {
                val queries = catalog.randomTitles(BATCH_QUERY_COUNT, Random(System.nanoTime()))
                val summaries = benchmarkEngine.runBatchBenchmark(queries)
                _uiState.update {
                    it.copy(
                        batchSummaries = summaries,
                        operationMessage = "Suite Batch ($BATCH_QUERY_COUNT consultas) completada en ${summaries.size} motores."
                    )
                }
            } finally {
                _uiState.update { it.copy(isBatchRunning = false) }
            }
        }
    }

    /**
     * El benchmark de crecimiento construye sus propios motores, así que solo necesita el
     * candado para copiar el catálogo: el resto corre sin bloquear búsquedas ni inserciones.
     */
    fun runScalingBenchmark() {
        if (_uiState.value.isScalingRunning) return
        _uiState.update { it.copy(isScalingRunning = true) }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val movies = mutex.withLock { catalog.all() }
                if (movies.isEmpty()) return@launch
                val result = scalingBenchmark.run(movies)
                _uiState.update {
                    it.copy(
                        scalingResult = result,
                        operationMessage = "Curva de crecimiento: ${result.sizes.size} tamaños × ${result.series.size} motores " +
                            "en ${fmt(result.totalTimeNs / 1_000_000.0, 0)} ms."
                    )
                }
            } finally {
                _uiState.update { it.copy(isScalingRunning = false) }
            }
        }
    }

    // --- Profile (cola FIFO y pila LIFO reales, persistidas) ---

    fun addToWatchlist(movie: Movie) {
        launchLocked {
            if (library.enqueue(movie)) {
                commitLibrary("\"${movie.title}\" encolada en Watchlist (FIFO).")
            } else {
                _uiState.update { it.copy(operationMessage = "\"${movie.title}\" ya está en la Watchlist.") }
            }
        }
    }

    fun watchNextFromWatchlist() {
        launchLocked {
            val next = library.watchNext() ?: return@launchLocked
            commitLibrary("Dequeue FIFO: \"${next.title}\" pasó a tu Diary (LIFO).")
        }
    }

    fun logMovieToDiary(movie: Movie, stars: Double) {
        launchLocked {
            library.logWatched(movie, stars)
            commitLibrary("Push LIFO: \"${movie.title}\" registrada con $stars★ en Diary.")
        }
    }

    fun popLastFromDiary() {
        launchLocked {
            val popped = library.popDiary() ?: return@launchLocked
            commitLibrary("Pop LIFO: se retiró \"${popped.movie.title}\" de la cima del Diary.")
        }
    }

    fun toggleFavorite(movie: Movie) {
        launchLocked {
            val nowFavorite = library.toggleFavorite(movie)
            commitLibrary(
                if (nowFavorite) "\"${movie.title}\" fijada en tus 4 Favoritas."
                else "\"${movie.title}\" retirada de Favoritas."
            )
        }
    }

    private fun persistLibrary() {
        runCatching { libraryStore.save(library.export()) }
    }

    private fun commitLibrary(message: String) {
        persistLibrary()
        val lib = library.snapshot()
        _uiState.update { it.withLibrary(lib).copy(operationMessage = message) }
    }

    // --- Proyección de dominio -> estado de UI ---

    /** Lo que depende de los motores y del catálogo, calculado fuera de [MutableStateFlow.update]. */
    private class EngineState(
        val stats: List<EngineStats>,
        val hash: HashTableTelemetry?,
        val inOrder: List<Movie>,
        val inOrderTimeNs: Long,
        val trees: Map<EngineId, List<TreeSnapshotNode>>,
        val totalLoaded: Int,
        val topPopular: List<Movie>,
        val recent: List<Movie>
    )

    private fun captureEngineState(): EngineState {
        val (inOrder, inOrderNs) = benchmarkEngine.inOrderCatalog()
        return EngineState(
            stats = benchmarkEngine.allStats(),
            hash = benchmarkEngine.hashTelemetry(),
            inOrder = inOrder,
            inOrderTimeNs = inOrderNs,
            trees = benchmarkEngine.treeSnapshots(TREE_SNAPSHOT_DEPTH),
            totalLoaded = catalog.size,
            topPopular = catalog.topBy(TOP_LIST_SIZE) { it.popularity },
            recent = catalog.topBy(TOP_LIST_SIZE) { it.releaseDate }
        )
    }

    private fun MovieUiState.withEngines(e: EngineState): MovieUiState {
        val bst = e.stats.firstOrNull { it.engineId == EngineId.BST_ORDERED }
        return copy(
            totalLoaded = e.totalLoaded,
            bstHeight = bst?.height ?: 0,
            theoreticalLog2N = bst?.theoreticalLog2N ?: 0.0,
            engineStats = e.stats,
            hashTelemetry = e.hash,
            inOrderMovies = e.inOrder,
            inOrderTimeNs = e.inOrderTimeNs,
            treeSnapshots = e.trees,
            topPopularMovies = e.topPopular,
            recentMovies = e.recent
        )
    }

    private fun MovieUiState.withLibrary(s: LibrarySnapshot): MovieUiState = copy(
        favoriteMovies = s.favorites,
        watchlistMovies = s.watchlist,
        diaryEntries = s.diary,
        starDistribution = s.starDistribution
    )

    private fun List<EngineStats>.heightOf(id: EngineId): Int =
        firstOrNull { it.engineId == id }?.height ?: 0

    private fun fmt(value: Double, decimals: Int): String =
        String.format(Locale.US, "%.${decimals}f", value)

    private companion object {
        const val TOP_LIST_SIZE = 30
        const val BATCH_QUERY_COUNT = 1_000
        const val TREE_SNAPSHOT_DEPTH = 4
    }
}
