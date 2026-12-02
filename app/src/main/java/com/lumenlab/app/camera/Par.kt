package com.lumenlab.app.camera

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.min

/**
 * Runs pixel loops on all processor cores. The work of every stacking and merging mode is a loop over the rows of a
 * picture where each row is independent, so splitting the rows between cores makes the same work several times faster.
 * Do not call [rows] from inside another [rows] body: the inner call would wait for threads the outer one is holding.
 */
object Par {
    private val cores = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)

    private val pool: ExecutorService = Executors.newFixedThreadPool(cores) { r ->
        Thread(r, "lumenlab-par").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }
    }

    /** Splits 0 until [n] into one chunk per core and runs [body] (start inclusive, end exclusive) on each at once. */
    fun rows(n: Int, body: (Int, Int) -> Unit) {
        if (n <= 0) return
        if (cores == 1 || n < 32) {
            body(0, n)
            return
        }
        val chunk = (n + cores - 1) / cores
        // Work runs at the priority of the thread that asked, so a low priority queue job stays low priority.
        val priority = Thread.currentThread().priority
        val tasks = ArrayList<Callable<Unit>>()
        var start = 0
        while (start < n) {
            val s = start
            val e = min(n, start + chunk)
            tasks += Callable {
                Thread.currentThread().priority = priority
                body(s, e)
            }
            start = e
        }
        for (f in pool.invokeAll(tasks)) get(f)
    }

    /** Waits for a result, rethrowing what the work threw (such as a cancelled queue job) as itself, not wrapped. */
    private fun <T> get(f: Future<T>): T =
        try {
            f.get()
        } catch (e: java.util.concurrent.ExecutionException) {
            throw e.cause ?: e
        }

    /** Runs [work] on a background thread, for loading the next photo while the current one is processed. */
    fun <T> submit(work: () -> T): Future<T> = pool.submit(Callable { work() })

    /** Runs [work] for every index 0 until [n] on the pool, keeping the results in order. */
    fun <T> map(n: Int, work: (Int) -> T): List<T> =
        pool.invokeAll((0 until n).map { i -> Callable { work(i) } }).map { get(it) }
}
