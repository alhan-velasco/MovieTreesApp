package com.alhan.movietreesapp.features.movies.domain.structures

/**
 * Real FIFO Queue backed by singly-linked nodes with [front] and [rear] pointers.
 * Used in CineBench to manage the user's Watchlist: the first film added is the next suggested.
 */
class MovieQueue<T> {
    private class Node<T>(
        val value: T,
        var next: Node<T>? = null
    )

    private var front: Node<T>? = null
    private var rear: Node<T>? = null

    var size: Int = 0
        private set

    fun isEmpty(): Boolean = size == 0

    fun enqueue(item: T) {
        val node = Node(item)
        if (rear == null) {
            front = node
            rear = node
        } else {
            rear!!.next = node
            rear = node
        }
        size++
    }

    fun dequeue(): T? {
        val head = front ?: return null
        front = head.next
        if (front == null) {
            rear = null
        }
        size--
        return head.value
    }

    fun peek(): T? = front?.value

    fun any(predicate: (T) -> Boolean): Boolean {
        var current = front
        while (current != null) {
            if (predicate(current.value)) return true
            current = current.next
        }
        return false
    }

    fun removeIf(predicate: (T) -> Boolean): Boolean {
        var current = front
        var prev: Node<T>? = null
        while (current != null) {
            if (predicate(current.value)) {
                if (prev == null) {
                    front = current.next
                } else {
                    prev.next = current.next
                }
                if (current === rear) {
                    rear = prev
                }
                size--
                return true
            }
            prev = current
            current = current.next
        }
        return false
    }

    fun toList(): List<T> {
        val result = ArrayList<T>(size)
        var current = front
        while (current != null) {
            result.add(current.value)
            current = current.next
        }
        return result
    }

    fun clear() {
        front = null
        rear = null
        size = 0
    }
}
