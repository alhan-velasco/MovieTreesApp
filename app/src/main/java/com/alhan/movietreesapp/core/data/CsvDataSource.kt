package com.alhan.movietreesapp.core.data

import android.content.Context
import com.alhan.movietreesapp.features.movies.domain.model.Movie
import java.io.Reader

class CsvDataSource(private val context: Context) {

    /**
     * Lee Movies.csv en streaming (búfer de 64 KB) y convierte cada registro en [Movie]
     * en cuanto se completa. Así no se mantiene en memoria el texto completo del CSV
     * (~3.4 MB → ~7 MB como String UTF-16) ni una lista intermedia con todos los tokens.
     * Soporta campos entre comillas con comas, saltos de línea y comillas escapadas ("").
     */
    fun readMovies(): List<Movie> {
        val movieList = ArrayList<Movie>(10_500)
        context.assets.open("Movies.csv").bufferedReader(Charsets.UTF_8).use { reader ->
            var isHeader = true
            parseCsv(reader) { tokens ->
                if (isHeader) {
                    isHeader = false
                } else {
                    toMovie(tokens)?.let(movieList::add)
                }
            }
        }
        movieList.trimToSize()
        return movieList
    }

    private fun toMovie(tokens: List<String>): Movie? {
        if (tokens.size < 11) return null
        val id = tokens[1].trim().toLongOrNull() ?: return null
        val title = tokens[2].trim()
        if (title.isEmpty()) return null
        val posterUrl = tokens.getOrNull(11)
            ?.trim()
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }

        return Movie(
            id = id,
            title = title,
            popularity = tokens[7].trim().toDoubleOrNull() ?: 0.0,
            releaseDate = tokens[8].trim(),
            voteAverage = tokens[9].trim().toDoubleOrNull() ?: 0.0,
            voteCount = tokens[10].trim().toIntOrNull() ?: 0,
            overview = tokens[4].trim(),
            originalLanguage = tokens[5].trim().ifEmpty { "en" },
            genreIds = parseGenreIds(tokens[6]),
            posterUrl = posterUrl
        )
    }

    private fun parseGenreIds(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("[").removeSuffix("]")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(',').mapNotNull { it.trim().toIntOrNull() }
    }

    private inline fun parseCsv(reader: Reader, onRecord: (List<String>) -> Unit) {
        val buffer = CharArray(64 * 1024)
        var fields = ArrayList<String>(12)
        val current = StringBuilder(256)
        var insideQuotes = false
        var pendingQuote = false // vimos '"' dentro de comillas; decidir con el siguiente char

        while (true) {
            val read = reader.read(buffer)
            if (read < 0) break
            for (i in 0 until read) {
                val ch = buffer[i]
                if (pendingQuote) {
                    pendingQuote = false
                    if (ch == '"') {
                        current.append('"') // comilla escapada ""
                        continue
                    }
                    insideQuotes = false // era el cierre; procesar ch normalmente abajo
                }
                if (insideQuotes) {
                    if (ch == '"') pendingQuote = true else current.append(ch)
                } else {
                    when (ch) {
                        '"' -> insideQuotes = true
                        ',' -> { fields.add(current.toString()); current.setLength(0) }
                        '\r' -> Unit
                        '\n' -> {
                            fields.add(current.toString()); current.setLength(0)
                            onRecord(fields)
                            fields = ArrayList(12)
                        }
                        else -> current.append(ch)
                    }
                }
            }
        }
        if (current.isNotEmpty() || fields.isNotEmpty()) {
            fields.add(current.toString())
            onRecord(fields)
        }
    }
}
