package com.alhan.movietreesapp.features.movies.domain.model

/**
 * Forma de inserción de [com.alhan.movietreesapp.features.movies.domain.tree.MovieTree].
 * La lista secuencial vive en LinearListEngine, no aquí.
 */
enum class TreeMode {
    /** Árbol binario de búsqueda ordenado por título (sin balanceo). */
    ORDERED,

    /** Cada nodo nuevo se convierte en la raíz: cadena por la izquierda (LIFO). */
    STACK,

    /** Cada nodo nuevo se cuelga al final de la espina derecha: cadena (FIFO). */
    QUEUE
}
