package br.com.ressonancia.prototype.persistence

import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Serializes persistence writes in strict FIFO order.
 *
 * - [DirectPersistenceLane] runs writes synchronously on the calling thread (default for JVM unit tests).
 * - [BackgroundPersistenceLane] runs all disk I/O on a single dedicated background IO thread, coalesces
 *   rapid transient updates (latest-wins), lets authoritative writes supersede unstarted transient drafts,
 *   and posts completion callbacks back to [mainExecutor].
 */
interface PersistenceLane {
    /** True when writes execute synchronously on the caller thread (unit-test default). */
    val isDirect: Boolean

    /**
     * Submits an authoritative write on the FIFO IO lane and delivers its result to [onComplete]
     * on the UI/main executor. When [supersedePendingTransient] is true, any unstarted coalesced
     * transient write is discarded so an older draft cannot overwrite a newer authoritative commit.
     */
    fun <T> submitAuthoritative(
        supersedePendingTransient: Boolean = true,
        write: () -> T,
        onComplete: (T) -> Unit
    )

    /**
     * Schedules a latest-wins coalesced transient write on the FIFO IO lane.
     * Rapid bursts while the IO lane is busy or within the coalesce window collapse into a single
     * write of the latest task.
     */
    fun submitCoalesced(write: () -> Unit)

    /**
     * Drains any pending coalesced write and blocks until all previously queued IO tasks complete.
     * Safe to call from the main thread (e.g., on ON_PAUSE / ON_STOP) because IO tasks post
     * [onComplete] asynchronously and never block waiting on the main thread.
     */
    fun flushPending()

    /** Flushes pending writes and releases any background worker resources. */
    fun shutdown()
}

/** Synchronous lane used by default in JVM unit tests. */
object DirectPersistenceLane : PersistenceLane {
    override val isDirect: Boolean = true

    override fun <T> submitAuthoritative(
        supersedePendingTransient: Boolean,
        write: () -> T,
        onComplete: (T) -> Unit
    ) {
        onComplete(write())
    }

    override fun submitCoalesced(write: () -> Unit) {
        write()
    }

    override fun flushPending() = Unit

    override fun shutdown() = Unit
}

/**
 * Single-threaded background IO lane with strict FIFO ordering and latest-wins transient coalescing.
 */
class BackgroundPersistenceLane(
    private val mainExecutor: Executor,
    threadName: String = "ressonancia-persistence-io",
    private val coalesceDelayMs: Long = 150L,
    private val flushTimeoutSeconds: Long = 10L
) : PersistenceLane {
    override val isDirect: Boolean = false

    private val ioExecutor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, threadName).apply {
            isDaemon = true
        }
    }

    private val pendingCoalesced = AtomicReference<(() -> Unit)?>(null)
    private val coalescedScheduled = AtomicBoolean(false)
    private val pendingCoalescedFuture = AtomicReference<ScheduledFuture<*>?>(null)
    private val inFlightTasks = AtomicInteger(0)

    override fun <T> submitAuthoritative(
        supersedePendingTransient: Boolean,
        write: () -> T,
        onComplete: (T) -> Unit
    ) {
        if (supersedePendingTransient) {
            cancelPendingCoalescedTimer()
            pendingCoalesced.set(null)
        }
        inFlightTasks.incrementAndGet()
        try {
            ioExecutor.execute {
                try {
                    val result = write()
                    mainExecutor.execute { onComplete(result) }
                } finally {
                    inFlightTasks.decrementAndGet()
                }
            }
        } catch (e: RejectedExecutionException) {
            inFlightTasks.decrementAndGet()
            throw e
        }
    }

    override fun submitCoalesced(write: () -> Unit) {
        pendingCoalesced.set(write)
        if (coalescedScheduled.compareAndSet(false, true)) {
            inFlightTasks.incrementAndGet()
            try {
                val task = Runnable {
                    try {
                        pendingCoalescedFuture.set(null)
                        drainCoalescedOnIoThread()
                    } finally {
                        inFlightTasks.decrementAndGet()
                    }
                }
                if (coalesceDelayMs > 0L) {
                    val future = ioExecutor.schedule(task, coalesceDelayMs, TimeUnit.MILLISECONDS)
                    pendingCoalescedFuture.set(future)
                } else {
                    ioExecutor.execute(task)
                }
            } catch (_: RejectedExecutionException) {
                coalescedScheduled.set(false)
                inFlightTasks.decrementAndGet()
            }
        }
    }

    override fun flushPending() {
        if (ioExecutor.isShutdown) return
        if (pendingCoalesced.get() == null && inFlightTasks.get() == 0) return
        cancelPendingCoalescedTimer()
        try {
            val barrier = ioExecutor.submit {
                drainCoalescedOnIoThread()
            }
            barrier.get(flushTimeoutSeconds, TimeUnit.SECONDS)
        } catch (_: RejectedExecutionException) {
            // Executor already shut down.
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (_: Exception) {
            // Best-effort flush timeout; do not crash lifecycle callbacks.
        }
    }

    override fun shutdown() {
        if (ioExecutor.isShutdown) return
        flushPending()
        ioExecutor.shutdown()
        try {
            ioExecutor.awaitTermination(flushTimeoutSeconds, TimeUnit.SECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private fun cancelPendingCoalescedTimer() {
        val future = pendingCoalescedFuture.getAndSet(null)
        if (future != null && future.cancel(false)) {
            coalescedScheduled.set(false)
            inFlightTasks.decrementAndGet()
        }
    }

    private fun drainCoalescedOnIoThread() {
        while (true) {
            coalescedScheduled.set(false)
            val task = pendingCoalesced.getAndSet(null) ?: return
            task()
        }
    }
}
