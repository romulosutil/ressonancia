package br.com.ressonancia.prototype.ui

import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch

internal interface ArtworkCache<K : Any, V : Any> {
    fun get(key: K): V?
    fun put(key: K, value: V)
}

internal class LruArtworkCache<K : Any, V : Any>(
    maxSizeBytes: Int,
    private val sizeOfEntry: (K, V) -> Int
) : ArtworkCache<K, V> {
    private val delegate = object : LruCache<K, V>(maxSizeBytes) {
        override fun sizeOf(key: K, value: V): Int = sizeOfEntry(key, value)
    }

    override fun get(key: K): V? = delegate.get(key)

    override fun put(key: K, value: V) {
        delegate.put(key, value)
    }
}

/**
 * Per-key single-flight coordinator so concurrent callers requesting the same key
 * share one decode or bake operation while distinct keys execute in parallel.
 */
internal class SingleFlight<K : Any, V> {
    private class InFlight<V> {
        val latch = CountDownLatch(1)
        @Volatile var result: V? = null
        @Volatile var error: Throwable? = null
    }

    private val inFlight = ConcurrentHashMap<K, InFlight<V>>()

    @Suppress("UNCHECKED_CAST")
    fun execute(key: K, cached: () -> V?, load: () -> V): V {
        cached()?.let { return it }
        while (true) {
            cached()?.let { return it }
            val mine = InFlight<V>()
            val existing = inFlight.putIfAbsent(key, mine)
            if (existing == null) {
                return try {
                    val value = cached() ?: load()
                    mine.result = value
                    value
                } catch (t: Throwable) {
                    mine.error = t
                    throw t
                } finally {
                    inFlight.remove(key, mine)
                    mine.latch.countDown()
                }
            } else {
                existing.latch.await()
                existing.error?.let { throw it }
                return cached() ?: (existing.result as V)
            }
        }
    }
}
