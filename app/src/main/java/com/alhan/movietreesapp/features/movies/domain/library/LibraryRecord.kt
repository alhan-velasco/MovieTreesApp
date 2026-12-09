package com.alhan.movietreesapp.features.movies.domain.library

data class StoredDiaryEntry(
    val movieId: Long,
    val stars: Double,
    val label: String,
    val order: Int
)

/** Forma persistible de [UserLibrary]: solo ids, en el orden natural de cada estructura. */
data class LibraryRecord(
    val favoriteIds: List<Long>,
    /** Del frente (próxima a ver) al final de la cola. */
    val watchlistIds: List<Long>,
    /** Del fondo a la cima de la pila: re-hacer push en este orden reconstruye la pila. */
    val diaryBottomToTop: List<StoredDiaryEntry>,
    val sequence: Int
)

/** Persistencia de la biblioteca. La implementación Android vive en la capa data. */
interface UserLibraryStore {
    /** null si nunca se guardó nada (primer arranque) o el contenido no se pudo leer. */
    fun load(): LibraryRecord?
    fun save(record: LibraryRecord)
}

/**
 * Formato de texto plano versionado, sin dependencias (org.json no existe en los tests JVM):
 *
 * ```
 * cinebench-library v1
 * seq<TAB>12
 * fav<TAB>1,2,3
 * watch<TAB>4,5
 * diary<TAB>movieId<TAB>stars<TAB>order<TAB>label
 * ```
 */
object LibraryRecordCodec {
    private const val HEADER = "cinebench-library v1"
    private const val SEP = '\t'

    fun encode(record: LibraryRecord): String = buildString {
        appendLine(HEADER)
        append("seq").append(SEP).append(record.sequence).append('\n')
        append("fav").append(SEP).append(record.favoriteIds.joinToString(",")).append('\n')
        append("watch").append(SEP).append(record.watchlistIds.joinToString(",")).append('\n')
        for (e in record.diaryBottomToTop) {
            append("diary").append(SEP)
                .append(e.movieId).append(SEP)
                .append(e.stars).append(SEP)
                .append(e.order).append(SEP)
                .append(sanitize(e.label)).append('\n')
        }
    }

    fun decode(text: String): LibraryRecord? {
        val lines = text.lines()
        if (lines.firstOrNull()?.trim() != HEADER) return null
        var sequence = 0
        var favorites = emptyList<Long>()
        var watchlist = emptyList<Long>()
        val diary = ArrayList<StoredDiaryEntry>()
        for (line in lines.drop(1)) {
            if (line.isBlank()) continue
            val parts = line.split(SEP)
            when (parts[0]) {
                "seq" -> sequence = parts.getOrNull(1)?.toIntOrNull() ?: 0
                "fav" -> favorites = parseIds(parts.getOrNull(1))
                "watch" -> watchlist = parseIds(parts.getOrNull(1))
                "diary" -> {
                    if (parts.size < 5) continue
                    val id = parts[1].toLongOrNull() ?: continue
                    val stars = parts[2].toDoubleOrNull() ?: continue
                    val order = parts[3].toIntOrNull() ?: continue
                    diary.add(StoredDiaryEntry(id, stars, parts[4], order))
                }
            }
        }
        return LibraryRecord(favorites, watchlist, diary, sequence)
    }

    private fun parseIds(raw: String?): List<Long> =
        raw.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }

    private fun sanitize(label: String): String =
        label.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
}
