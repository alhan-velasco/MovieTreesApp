package com.alhan.movietreesapp.features.movies.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alhan.movietreesapp.features.movies.domain.engine.EngineId
import com.alhan.movietreesapp.features.movies.domain.engine.EngineInsertMetric
import com.alhan.movietreesapp.features.movies.domain.engine.EngineSearchMetric
import com.alhan.movietreesapp.features.movies.domain.engine.MovieBenchmarkEngine
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import com.alhan.movietreesapp.features.movies.domain.model.SortAlgorithm
import com.alhan.movietreesapp.features.movies.domain.model.SortCriterion
import com.alhan.movietreesapp.features.movies.domain.repository.MovieRepository
import com.alhan.movietreesapp.features.movies.domain.sort.MovieSorter
import com.alhan.movietreesapp.features.movies.domain.structures.MovieQueue
import com.alhan.movietreesapp.features.movies.domain.structures.MovieStack
import com.alhan.movietreesapp.features.movies.presentation.state.CineTab
import com.alhan.movietreesapp.features.movies.presentation.state.DiaryEntry
import com.alhan.movietreesapp.features.movies.presentation.state.MovieUiState
import com.alhan.movietreesapp.features.movies.presentation.state.SearchFilterMode
import com.alhan.movietreesapp.features.movies.presentation.state.StressTestSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random
import kotlin.system.measureNanoTime

class MovieViewModel(
    private val repository: MovieRepository,
    private val benchmarkEngine: MovieBenchmarkEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieUiState())
    val uiState: StateFlow<MovieUiState> = _uiState.asStateFlow()

    private val mutex = Mutex()
    private val allMovies = mutableListOf<Movie>()
    private var maxMovieId: Long = 0L
    private var diarySequence = 0

    // Real FIFO Queue and LIFO Stack structures backing Profile / Watchlist / Diary
    private val watchlistQueue = MovieQueue<Movie>()
    private val diaryStack = MovieStack<DiaryEntry>()

    init {
        loadDataset()
    }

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

    fun inspectMovie(movie: Movie) {
        _uiState.update { it.copy(selectedMovieDetail = movie) }
        searchMovie(movie.title, pushConsultToDiary = true, openDetail = true)
    }

    fun dismissMovieDetail() {
        _uiState.update { it.copy(selectedMovieDetail = null) }
    }

    fun loadDataset() {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                _uiState.update {
                    it.copy(
                        isLoading = true,
                        operationMessage = "Cargando CSV y construyendo 6 motores en paralelo..."
                    )
                }

                try {
                    var movies: List<Movie> = emptyList()
                    val csvTimeMs = measureNanoTime {
                        movies = repository.loadMoviesFromCsv()
                    } / 1_000_000.0

                    allMovies.clear()
                    allMovies.addAll(movies)
                    maxMovieId = movies.maxOfOrNull { it.id } ?: 0L

                    val builds = benchmarkEngine.buildAll(movies)
                    val stats = benchmarkEngine.allStats()
                    val bstStats = stats.firstOrNull { it.engineId == EngineId.BST_ORDERED }
                    val hashTelemetry = benchmarkEngine.hashTelemetry()
                    val (inOrder, inOrderTimeNs) = benchmarkEngine.inOrderCatalog()

                    val topPopular = movies.sortedByDescending { it.popularity }.take(30)
                    val recent = movies.sortedByDescending { it.releaseDate }.take(30)
                    val initialSort = MovieSorter.sort(
                        movies = movies,
                        algorithm = SortAlgorithm.QUICK_SORT,
                        criterion = SortCriterion.POPULARITY
                    )

                    val genresPresent = movies.flatMap { it.genres }.distinct().sorted()
                        .ifEmpty { Movie.ALL_GENRE_NAMES }
                    val yearsPresent = movies.map { it.releaseYear }
                        .filter { it in 1920..2030 }
                        .distinct()
                        .sortedDescending()
                        .take(15)
                        .ifEmpty { listOf(2026, 2025, 2024, 2023) }

                    seedUserProfileIfEmpty(topPopular)

                    val defaultGenre = genresPresent.firstOrNull() ?: "Thriller"
                    val defaultYear = yearsPresent.firstOrNull() ?: 2026

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            totalLoaded = movies.size,
                            bstHeight = bstStats?.height ?: 0,
                            theoreticalLog2N = bstStats?.theoreticalLog2N ?: 0.0,
                            csvLoadTimeMs = csvTimeMs,
                            buildMetrics = builds,
                            engineStats = stats,
                            hashTelemetry = hashTelemetry,
                            inOrderMovies = inOrder,
                            inOrderTimeNs = inOrderTimeNs,
                            topPopularMovies = topPopular,
                            recentMovies = recent,
                            activeSortAlgorithm = SortAlgorithm.QUICK_SORT,
                            activeSortCriterion = SortCriterion.POPULARITY,
                            lastSortResult = initialSort,
                            availableGenres = genresPresent,
                            availableYears = yearsPresent,
                            selectedGenreFilter = defaultGenre,
                            selectedYearFilter = defaultYear,
                            filteredBrowseMovies = filterMovies(
                                mode = it.searchFilterMode,
                                genre = defaultGenre,
                                year = defaultYear
                            ),
                            searchResult = null,
                            searchMetrics = emptyList(),
                            insertMetrics = emptyList(),
                            batchSummaries = emptyList(),
                            stressTestSummary = null,
                            watchlistMovies = watchlistQueue.toList(),
                            diaryEntries = diaryStack.toList(),
                            starDistribution = computeStarDistribution(),
                            operationMessage = "${movies.size} películas cargadas en ${stats.size} motores simultáneos."
                        )
                    }
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            operationMessage = "Error al cargar: ${e.message ?: e::class.simpleName}"
                        )
                    }
                }
            }
        }
    }

    private fun seedUserProfileIfEmpty(topPopular: List<Movie>) {
        if (_uiState.value.favoriteMovies.isEmpty() && topPopular.isNotEmpty()) {
            _uiState.update { it.copy(favoriteMovies = topPopular.take(4)) }
        }
        if (watchlistQueue.isEmpty() && topPopular.size > 4) {
            topPopular.drop(4).take(4).forEach { watchlistQueue.enqueue(it) }
        }
        if (diaryStack.isEmpty() && topPopular.size > 8) {
            val seedRatings = listOf(3.0, 3.5, 4.0, 4.5, 5.0, 4.0)
            topPopular.drop(8).take(6).forEachIndexed { idx, movie ->
                diarySequence++
                diaryStack.push(
                    DiaryEntry(
                        movie = movie,
                        userStars = seedRatings.getOrElse(idx) { movie.starRating },
                        actionLabel = "Vista",
                        entryOrder = diarySequence
                    )
                )
            }
        }
    }

    fun sortCatalog(algorithm: SortAlgorithm, criterion: SortCriterion) {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                if (allMovies.isEmpty()) return@withLock
                _uiState.update {
                    it.copy(
                        isSorting = true,
                        activeSortAlgorithm = algorithm,
                        activeSortCriterion = criterion
                    )
                }
                val result = MovieSorter.sort(allMovies, algorithm, criterion)
                _uiState.update {
                    it.copy(
                        isSorting = false,
                        lastSortResult = result,
                        operationMessage = "${algorithm.displayName} ordenó ${result.sortedMovies.size} títulos en ${String.format("%.2f", result.timeMs)} ms."
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSearchFilterMode(mode: SearchFilterMode) {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                searchFilterMode = mode,
                filteredBrowseMovies = filterMovies(
                    mode = mode,
                    genre = state.selectedGenreFilter,
                    year = state.selectedYearFilter
                )
            )
        }
    }

    fun selectGenreFilter(genre: String) {
        _uiState.update {
            it.copy(
                selectedGenreFilter = genre,
                searchFilterMode = SearchFilterMode.GENRE,
                filteredBrowseMovies = filterMovies(SearchFilterMode.GENRE, genre, it.selectedYearFilter)
            )
        }
    }

    fun selectYearFilter(year: Int) {
        _uiState.update {
            it.copy(
                selectedYearFilter = year,
                searchFilterMode = SearchFilterMode.YEAR,
                filteredBrowseMovies = filterMovies(SearchFilterMode.YEAR, it.selectedGenreFilter, year)
            )
        }
    }

    private fun filterMovies(mode: SearchFilterMode, genre: String, year: Int): List<Movie> {
        return when (mode) {
            SearchFilterMode.EXACT_TITLE -> emptyList()
            SearchFilterMode.GENRE -> allMovies
                .filter { movie -> movie.genres.any { it.equals(genre, ignoreCase = true) } }
                .sortedByDescending { it.popularity }
                .take(60)
            SearchFilterMode.YEAR -> allMovies
                .filter { it.releaseYear == year }
                .sortedByDescending { it.popularity }
                .take(60)
        }
    }

    fun searchMovie(
        title: String,
        pushConsultToDiary: Boolean = true,
        openDetail: Boolean = false
    ) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                val metrics = benchmarkEngine.searchAll(title)
                    .sortedWith(compareBy<EngineSearchMetric> { it.steps }.thenBy { it.timeNs })
                val foundMovie = metrics.firstNotNullOfOrNull { it.foundMovie }

                if (foundMovie != null && pushConsultToDiary) {
                    val top = diaryStack.peek()
                    if (top?.movie?.id != foundMovie.id) {
                        diarySequence++
                        diaryStack.push(
                            DiaryEntry(
                                movie = foundMovie,
                                userStars = foundMovie.starRating,
                                actionLabel = "Consultada",
                                entryOrder = diarySequence
                            )
                        )
                    }
                }

                _uiState.update {
                    it.copy(
                        searchQuery = title,
                        searchResult = foundMovie,
                        searchMetrics = metrics,
                        selectedMovieDetail = if (openDetail && foundMovie != null) foundMovie else it.selectedMovieDetail,
                        diaryEntries = diaryStack.toList(),
                        starDistribution = computeStarDistribution(),
                        operationMessage = if (foundMovie != null) {
                            "Búsqueda simultánea completada en ${metrics.size} motores."
                        } else {
                            "Película \"$title\" no encontrada en ningún motor."
                        }
                    )
                }
            }
        }
    }

    fun benchmarkInsert(
        title: String,
        year: Int = 2026,
        genre: String = "Sci-Fi",
        rating5: Double = 4.0,
        overview: String = "",
        posterUrl: String = ""
    ) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                val alreadyExists = benchmarkEngine.searchAll(title).any { it.foundMovie != null }
                if (alreadyExists) {
                    _uiState.update {
                        it.copy(operationMessage = "Ya existe una película titulada \"$title\". No se insertó.")
                    }
                    return@withLock
                }

                maxMovieId += 1
                val genreId = Movie.genreIdForName(genre)
                val newMovie = Movie(
                    id = maxMovieId,
                    title = title.trim(),
                    popularity = 95.0,
                    voteAverage = (rating5 * 2.0).coerceIn(1.0, 10.0),
                    voteCount = 1,
                    releaseDate = "${year.coerceIn(1900, 2030)}-06-15",
                    overview = overview.trim(),
                    originalLanguage = "es",
                    genreIds = listOfNotNull(genreId),
                    genres = listOf(genre),
                    posterUrl = posterUrl.trim().takeIf { it.startsWith("http") }
                )

                val metrics = benchmarkEngine.insertAll(newMovie)
                    .sortedWith(compareBy<EngineInsertMetric> { it.steps }.thenBy { it.timeNs })
                allMovies.add(newMovie)

                refreshCatalogAndStatsAfterMutation(
                    insertMetrics = metrics,
                    lastInserted = newMovie,
                    message = "Película '${newMovie.title}' insertada en paralelo en ${metrics.size} motores."
                )
            }
        }
    }

    fun runStressInsert(count: Int = 250) {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                _uiState.update { it.copy(isStressRunning = true) }

                val hashBefore = benchmarkEngine.hashTelemetry()
                val bstBefore = benchmarkEngine.allStats()
                    .firstOrNull { it.engineId == EngineId.BST_ORDERED }?.height ?: 0
                val genres = Movie.ALL_GENRE_NAMES
                var lastMetrics: List<EngineInsertMetric> = emptyList()
                var lastMovie: Movie? = null

                val totalNs = measureNanoTime {
                    repeat(count) { idx ->
                        maxMovieId += 1
                        val genre = genres[idx % genres.size]
                        val movie = Movie(
                            id = maxMovieId,
                            title = "CineBench Stress #$maxMovieId",
                            popularity = 40.0 + (idx % 60),
                            voteAverage = 6.0 + (idx % 4),
                            voteCount = 10 + idx,
                            releaseDate = "${2015 + (idx % 12)}-05-10",
                            overview = "Registro sintético de prueba de estrés en RAM.",
                            genreIds = listOfNotNull(Movie.genreIdForName(genre)),
                            genres = listOf(genre)
                        )
                        allMovies.add(movie)
                        lastMetrics = benchmarkEngine.insertAll(movie)
                        lastMovie = movie
                    }
                }

                val hashAfter = benchmarkEngine.hashTelemetry()
                val bstAfter = benchmarkEngine.allStats()
                    .firstOrNull { it.engineId == EngineId.BST_ORDERED }?.height ?: bstBefore
                val rehashesTriggered = (hashAfter?.rehashCount ?: 0) - (hashBefore?.rehashCount ?: 0)

                val summary = StressTestSummary(
                    insertedCount = count,
                    totalTimeMs = totalNs / 1_000_000.0,
                    rehashesTriggered = rehashesTriggered,
                    loadFactorBefore = hashBefore?.loadFactor ?: 0.0,
                    loadFactorAfter = hashAfter?.loadFactor ?: 0.0,
                    bstHeightBefore = bstBefore,
                    bstHeightAfter = bstAfter
                )

                refreshCatalogAndStatsAfterMutation(
                    insertMetrics = lastMetrics.sortedWith(compareBy<EngineInsertMetric> { it.steps }.thenBy { it.timeNs }),
                    lastInserted = lastMovie,
                    stressSummary = summary,
                    message = "Estrés: +$count películas insertadas en ${String.format("%.1f", summary.totalTimeMs)} ms ($rehashesTriggered rehashes)."
                )
            }
        }
    }

    private fun refreshCatalogAndStatsAfterMutation(
        insertMetrics: List<EngineInsertMetric> = _uiState.value.insertMetrics,
        lastInserted: Movie? = _uiState.value.lastInsertedMovie,
        stressSummary: StressTestSummary? = _uiState.value.stressTestSummary,
        message: String
    ) {
        val stats = benchmarkEngine.allStats()
        val bstStats = stats.firstOrNull { it.engineId == EngineId.BST_ORDERED }
        val hashTelemetry = benchmarkEngine.hashTelemetry()
        val (inOrder, inOrderTimeNs) = benchmarkEngine.inOrderCatalog()
        val topPopular = allMovies.sortedByDescending { it.popularity }.take(30)
        val recent = allMovies.sortedByDescending { it.releaseDate }.take(30)
        val currentState = _uiState.value

        _uiState.update {
            it.copy(
                isStressRunning = false,
                totalLoaded = bstStats?.itemCount ?: allMovies.size,
                bstHeight = bstStats?.height ?: it.bstHeight,
                theoreticalLog2N = bstStats?.theoreticalLog2N ?: it.theoreticalLog2N,
                engineStats = stats,
                hashTelemetry = hashTelemetry,
                inOrderMovies = inOrder,
                inOrderTimeNs = inOrderTimeNs,
                topPopularMovies = topPopular,
                recentMovies = recent,
                filteredBrowseMovies = filterMovies(
                    currentState.searchFilterMode,
                    currentState.selectedGenreFilter,
                    currentState.selectedYearFilter
                ),
                insertMetrics = insertMetrics,
                lastInsertedMovie = lastInserted,
                stressTestSummary = stressSummary,
                operationMessage = message
            )
        }
    }

    fun deleteMovie(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                val deleted = benchmarkEngine.deleteAll(title)
                if (deleted) {
                    val key = Movie.normalize(title)
                    allMovies.removeAll { it.titleKey == key }
                    watchlistQueue.removeIf { it.titleKey == key }
                }
                val stats = benchmarkEngine.allStats()
                val bstStats = stats.firstOrNull { it.engineId == EngineId.BST_ORDERED }
                val hashTelemetry = benchmarkEngine.hashTelemetry()
                val (inOrder, inOrderTimeNs) = benchmarkEngine.inOrderCatalog()

                _uiState.update {
                    it.copy(
                        totalLoaded = bstStats?.itemCount ?: allMovies.size,
                        bstHeight = bstStats?.height ?: it.bstHeight,
                        theoreticalLog2N = bstStats?.theoreticalLog2N ?: it.theoreticalLog2N,
                        engineStats = stats,
                        hashTelemetry = hashTelemetry,
                        inOrderMovies = inOrder,
                        inOrderTimeNs = inOrderTimeNs,
                        watchlistMovies = watchlistQueue.toList(),
                        searchResult = if (deleted) null else it.searchResult,
                        selectedMovieDetail = if (deleted) null else it.selectedMovieDetail,
                        operationMessage = if (deleted) {
                            "Película \"$title\" eliminada de los 6 motores."
                        } else {
                            "Título no encontrado."
                        }
                    )
                }
            }
        }
    }

    fun runBatch1000() {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                if (allMovies.isEmpty()) return@withLock
                _uiState.update { it.copy(isBatchRunning = true) }

                val random = Random(System.nanoTime())
                val queryCount = 1000
                val queries = List(queryCount) {
                    allMovies[random.nextInt(allMovies.size)].title
                }
                val summaries = benchmarkEngine.runBatchBenchmark(queries)

                _uiState.update {
                    it.copy(
                        isBatchRunning = false,
                        batchSummaries = summaries,
                        operationMessage = "Suite Batch ($queryCount consultas) completada en ${summaries.size} motores."
                    )
                }
            }
        }
    }

    // --- Profile Tab Actions (Real FIFO Queue & LIFO Stack) ---

    fun addToWatchlist(movie: Movie) {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                if (!watchlistQueue.any { it.id == movie.id }) {
                    watchlistQueue.enqueue(movie)
                    _uiState.update {
                        it.copy(
                            watchlistMovies = watchlistQueue.toList(),
                            operationMessage = "\"${movie.title}\" encolada en Watchlist (FIFO)."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(operationMessage = "\"${movie.title}\" ya está en la Watchlist.")
                    }
                }
            }
        }
    }

    fun watchNextFromWatchlist() {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                val nextMovie = watchlistQueue.dequeue() ?: return@withLock
                diarySequence++
                diaryStack.push(
                    DiaryEntry(
                        movie = nextMovie,
                        userStars = nextMovie.starRating,
                        actionLabel = "Watchlist → Vista",
                        entryOrder = diarySequence
                    )
                )
                _uiState.update {
                    it.copy(
                        watchlistMovies = watchlistQueue.toList(),
                        diaryEntries = diaryStack.toList(),
                        starDistribution = computeStarDistribution(),
                        operationMessage = "Dequeue FIFO: \"${nextMovie.title}\" pasó a tu Diary (LIFO)."
                    )
                }
            }
        }
    }

    fun logMovieToDiary(movie: Movie, stars: Double) {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                diarySequence++
                diaryStack.push(
                    DiaryEntry(
                        movie = movie,
                        userStars = stars,
                        actionLabel = "Vista",
                        entryOrder = diarySequence
                    )
                )
                watchlistQueue.removeIf { it.id == movie.id }
                _uiState.update {
                    it.copy(
                        watchlistMovies = watchlistQueue.toList(),
                        diaryEntries = diaryStack.toList(),
                        starDistribution = computeStarDistribution(),
                        operationMessage = "Push LIFO: \"${movie.title}\" registrada con $stars★ en Diary."
                    )
                }
            }
        }
    }

    fun popLastFromDiary() {
        viewModelScope.launch(Dispatchers.Default) {
            mutex.withLock {
                val popped = diaryStack.pop() ?: return@withLock
                _uiState.update {
                    it.copy(
                        diaryEntries = diaryStack.toList(),
                        starDistribution = computeStarDistribution(),
                        operationMessage = "Pop LIFO: se retiró \"${popped.movie.title}\" de la cima del Diary."
                    )
                }
            }
        }
    }

    fun toggleFavorite(movie: Movie) {
        _uiState.update { state ->
            val current = state.favoriteMovies.toMutableList()
            val exists = current.any { it.id == movie.id }
            if (exists) {
                current.removeAll { it.id == movie.id }
            } else {
                if (current.size >= 4) {
                    current.removeAt(current.lastIndex)
                }
                current.add(0, movie)
            }
            state.copy(
                favoriteMovies = current,
                operationMessage = if (exists) {
                    "\"${movie.title}\" retirada de Favoritas."
                } else {
                    "\"${movie.title}\" fijada en tus 4 Favoritas."
                }
            )
        }
    }

    private fun computeStarDistribution(): Map<Double, Int> {
        val buckets = listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0)
            .associateWith { 0 }
            .toMutableMap()
        for (entry in diaryStack.toList()) {
            val key = ((entry.userStars * 2.0).toInt() / 2.0).coerceIn(0.5, 5.0)
            buckets[key] = (buckets[key] ?: 0) + 1
        }
        return buckets
    }
}
