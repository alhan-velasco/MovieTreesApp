package com.alhan.movietreesapp.features.movies.domain.structures

/**
 * Real LIFO Stack backed by singly-linked nodes with a [top] pointer.
 * Used in CineBench to manage the user's Diary / Recent History: the most recently logged
 * or inspected film sits at the top.
 */
class MovieStack<T> {
    private class Node<T>(
        val value: T,
        var next: Node<T>? = null
    )

    private var top: Node<T>? = null

    var size: Int = 0
        private set

    fun isEmpty(): Boolean = size == 0

    fun push(item: T) {
        top = Node(value = item, next = top)
        size++
    }

    fun pop(): T? {
        val head = top ?: return null
        top = head.next
        size--
        return head.value
    }

    fun peek(): T? = top?.value

    fun toList(): List<T> {
        val result = ArrayList<T>(size)
        var current = top
        while (current != null) {
            result.add(current.value)
            current = current.next
        }
        return result
    }

    fun clear() {
        top = null
        size = 0
    }
}
