package com.alhan.movietreesapp.features.movies.data

import android.content.Context
import com.alhan.movietreesapp.features.movies.domain.library.LibraryRecord
import com.alhan.movietreesapp.features.movies.domain.library.LibraryRecordCodec
import com.alhan.movietreesapp.features.movies.domain.library.UserLibraryStore

/**
 * Guarda la biblioteca (Favoritas, Watchlist, Diario) en SharedPreferences.
 * Son unos pocos cientos de bytes: no justifica Room ni una dependencia extra.
 * [save] usa apply(): escribe en disco en segundo plano sin bloquear al llamador.
 */
class SharedPrefsUserLibraryStore(context: Context) : UserLibraryStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): LibraryRecord? =
        prefs.getString(KEY_RECORD, null)?.let(LibraryRecordCodec::decode)

    override fun save(record: LibraryRecord) {
        prefs.edit().putString(KEY_RECORD, LibraryRecordCodec.encode(record)).apply()
    }

    private companion object {
        const val PREFS_NAME = "cinebench_library"
        const val KEY_RECORD = "library_record"
    }
}
