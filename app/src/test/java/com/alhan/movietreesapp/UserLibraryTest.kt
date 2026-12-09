package com.alhan.movietreesapp

import com.alhan.movietreesapp.TestMovies.movie
import com.alhan.movietreesapp.features.movies.domain.library.LibraryRecord
import com.alhan.movietreesapp.features.movies.domain.library.LibraryRecordCodec
import com.alhan.movietreesapp.features.movies.domain.library.StoredDiaryEntry
import com.alhan.movietreesapp.features.movies.domain.library.UserLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserLibraryTest {

    private val movies = (1L..20L).map { movie(it, "Film $it") }
    private val byId = movies.associateBy { it.id }

    @Test
    fun `watchlist is FIFO and watching moves the film to the diary top`() {
        val lib = UserLibrary()
        assertTrue(lib.enqueue(movies[0]))
        assertTrue(lib.enqueue(movies[1]))
        assertFalse(lib.enqueue(movies[0]))

        assertEquals(movies[0], lib.watchNext())
        val snap = lib.snapshot()
        assertEquals(listOf(movies[1]), snap.watchlist)
        assertEquals(movies[0], snap.diary.first().movie)
        assertEquals(UserLibrary.LABEL_FROM_WATCHLIST, snap.diary.first().actionLabel)
    }

    @Test
    fun `diary is LIFO and consults are not repeated on top`() {
        val lib = UserLibrary()
        lib.logWatched(movies[0], 4.0)
        assertTrue(lib.logConsulted(movies[1]))
        assertFalse(lib.logConsulted(movies[1]))
        assertEquals(movies[1], lib.popDiary()?.movie)
        assertEquals(movies[0], lib.popDiary()?.movie)
        assertNull(lib.popDiary())
    }

    @Test
    fun `logging a watched film removes it from the watchlist`() {
        val lib = UserLibrary()
        lib.enqueue(movies[0])
        lib.logWatched(movies[0], 5.0)
        assertTrue(lib.snapshot().watchlist.isEmpty())
    }

    @Test
    fun `favorites cap at four and drop the oldest`() {
        val lib = UserLibrary()
        (0..4).forEach { assertTrue(lib.toggleFavorite(movies[it])) }
        val favs = lib.snapshot().favorites
        assertEquals(listOf(movies[4], movies[3], movies[2], movies[1]), favs)
        assertFalse(lib.toggleFavorite(movies[2]))
        assertEquals(3, lib.snapshot().favorites.size)
    }

    @Test
    fun `forget removes from favorites and watchlist but keeps diary history`() {
        val lib = UserLibrary()
        lib.toggleFavorite(movies[0])
        lib.enqueue(movies[0])
        lib.logConsulted(movies[0])
        lib.forget(movies[0].titleKey)
        val snap = lib.snapshot()
        assertTrue(snap.favorites.isEmpty())
        assertTrue(snap.watchlist.isEmpty())
        assertEquals(1, snap.diary.size)
    }

    @Test
    fun `export and restore round-trip preserves order of every structure`() {
        val lib = UserLibrary()
        lib.seed(movies)
        lib.logWatched(movies[15], 2.5)
        val before = lib.snapshot()

        val restored = UserLibrary()
        restored.restore(lib.export(), byId::get)
        assertEquals(before, restored.snapshot())

        // La secuencia continúa sin repetir números de entrada.
        restored.logWatched(movies[16], 3.0)
        val orders = restored.snapshot().diary.map { it.entryOrder }
        assertEquals(orders.distinct(), orders)
        assertEquals(orders.sortedDescending(), orders)
    }

    @Test
    fun `restore drops films missing from the catalog`() {
        val record = LibraryRecord(
            favoriteIds = listOf(1L, 999L),
            watchlistIds = listOf(998L, 2L),
            diaryBottomToTop = listOf(StoredDiaryEntry(997L, 3.0, "Vista", 1), StoredDiaryEntry(3L, 4.0, "Vista", 2)),
            sequence = 2
        )
        val lib = UserLibrary()
        lib.restore(record, byId::get)
        val snap = lib.snapshot()
        assertEquals(listOf(1L), snap.favorites.map { it.id })
        assertEquals(listOf(2L), snap.watchlist.map { it.id })
        assertEquals(listOf(3L), snap.diary.map { it.movie.id })
    }

    @Test
    fun `star distribution buckets half stars`() {
        val lib = UserLibrary()
        lib.logWatched(movies[0], 4.5)
        lib.logWatched(movies[1], 4.5)
        lib.logWatched(movies[2], 1.0)
        val dist = lib.snapshot().starDistribution
        assertEquals(2, dist[4.5])
        assertEquals(1, dist[1.0])
        assertEquals(3, dist.values.sum())
    }

    @Test
    fun `codec round-trips and sanitizes labels`() {
        val record = LibraryRecord(
            favoriteIds = listOf(1L, 2L),
            watchlistIds = emptyList(),
            diaryBottomToTop = listOf(StoredDiaryEntry(5L, 3.5, "Watchlist → Vista", 7)),
            sequence = 7
        )
        assertEquals(record, LibraryRecordCodec.decode(LibraryRecordCodec.encode(record)))

        val tricky = record.copy(diaryBottomToTop = listOf(StoredDiaryEntry(5L, 3.5, "a\tb\nc", 1)))
        val decoded = LibraryRecordCodec.decode(LibraryRecordCodec.encode(tricky))!!
        assertEquals("a b c", decoded.diaryBottomToTop.single().label)
    }

    @Test
    fun `codec rejects unknown content and skips corrupt lines`() {
        assertNull(LibraryRecordCodec.decode(""))
        assertNull(LibraryRecordCodec.decode("otra cosa"))
        val decoded = LibraryRecordCodec.decode(
            "cinebench-library v1\nseq\t3\nfav\t1,x,2\ndiary\tbad\t1\t1\tVista\ndiary\t4\t2.0\t3\tVista\n"
        )!!
        assertEquals(listOf(1L, 2L), decoded.favoriteIds)
        assertEquals(listOf(4L), decoded.diaryBottomToTop.map { it.movieId })
        assertEquals(3, decoded.sequence)
    }
}
